package org.delcom.ifs25037springbootsmartcanteen.adapter.ai;

import org.delcom.ifs25037springbootsmartcanteen.domain.entity.AiWasteRecommendation;
import org.delcom.ifs25037springbootsmartcanteen.domain.entity.FoodCategory;
import org.delcom.ifs25037springbootsmartcanteen.domain.entity.MealSession;
import org.delcom.ifs25037springbootsmartcanteen.domain.entity.WasteRecord;
import org.delcom.ifs25037springbootsmartcanteen.domain.entity.WasteSummary;
import org.delcom.ifs25037springbootsmartcanteen.domain.entity.WeatherCondition;
import org.delcom.ifs25037springbootsmartcanteen.domain.exception.DomainException;
import org.delcom.ifs25037springbootsmartcanteen.domain.exception.ValidationException;
import org.delcom.ifs25037springbootsmartcanteen.domain.repository.ICanteenAiService;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class OpenAiCanteenService implements ICanteenAiService {
    private final String endpoint;
    private final String apiKey;
    private final String model;
    private final HttpClient httpClient;

    public OpenAiCanteenService(String endpoint, String apiKey, String model) {
        this(endpoint, apiKey, model, HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(15)).build());
    }

    public OpenAiCanteenService(String endpoint, String apiKey, String model, HttpClient httpClient) {
        this.endpoint = normalizeEndpoint(endpoint);
        this.apiKey = apiKey == null ? "" : apiKey.trim();
        this.model = (model == null || model.isBlank()) ? "delcom-gpt" : model.trim();
        this.httpClient = httpClient;
    }

    @Override
    public List<AiWasteRecommendation> generatePredictionPlan(
            String scenarioPrompt,
            WeatherCondition targetWeather,
            List<WasteRecord> history
    ) throws DomainException {
        ensureConfigured();
        String systemPrompt = "Anda adalah konsultan operasional kantin SmartCanteen. "
                + "Balas HANYA JSON array berisi 3 sampai 5 rekomendasi menu. Setiap item wajib memiliki key: "
                + "menuName (string), category (MAKANAN_BERAT|LAUK_PAUK|SAYURAN|MINUMAN|SNACK), "
                + "mealSession (SARAPAN|MAKAN_SIANG|MAKAN_MALAM), recommendedPortions (int), "
                + "predictedWastePercent (number), unitCostRp (int), actionPlan (string bahasa Indonesia).";

        StringBuilder userPrompt = new StringBuilder();
        userPrompt.append("Skenario besok: ").append(scenarioPrompt)
                .append(". Perkiraan cuaca: ").append(targetWeather.label()).append(". ");
        appendHistoryContext(userPrompt, history);

        String content = callChatCompletions(systemPrompt, userPrompt.toString());
        return parseRecommendations(content, targetWeather);
    }

    @Override
    public String analyzeWasteInsights(List<WasteRecord> history, WasteSummary summary) throws DomainException {
        ensureConfigured();
        String systemPrompt = "Anda adalah analis data food waste kantin kampus. Berikan ringkasan analisis singkat dan 4 langkah aksi konkret dalam bahasa Indonesia. "
                + "Tulis dalam teks biasa yang rapi tanpa format Markdown (tanpa **, ##, ---, atau >).";
        StringBuilder userPrompt = new StringBuilder();
        userPrompt.append(String.format(
                Locale.ROOT,
                "Total catatan: %d, Dimasak: %d, Terjual: %d, Sisa: %d (%.1f%%), Estimasi rugi: Rp %d, Menu paling boros: %s. ",
                summary.totalRecords(),
                summary.totalPreparedPortions(),
                summary.totalSoldPortions(),
                summary.totalLeftoverPortions(),
                summary.averageWastePercentage(),
                summary.totalEstimatedLossRp(),
                summary.topWastefulMenu()
        ));
        appendHistoryContext(userPrompt, history);
        return cleanPlainText(callChatCompletions(systemPrompt, userPrompt.toString()));
    }

    private String cleanPlainText(String text) {
        return text
                .replace("**", "")
                .replaceAll("(?m)^#{1,6}\\s*", "")
                .replaceAll("(?m)^>\\s*", "")
                .replaceAll("(?m)^---+\\s*$", "")
                .trim();
    }

    private void ensureConfigured() throws ValidationException {
        if (endpoint.isEmpty() || apiKey.isEmpty() || "your-delcom-api-key-here".equals(apiKey)) {
            throw new ValidationException("Konfigurasi Delcom OPENAI_KEY pada file .env belum diisi");
        }
        if (!endpoint.startsWith("https://") && !endpoint.startsWith("http://")) {
            throw new ValidationException("Endpoint AI harus menggunakan protokol HTTP atau HTTPS");
        }
    }

    private String callChatCompletions(String systemPrompt, String userPrompt) throws DomainException {
        String body = "{\"model\":\"" + SimpleJson.escape(model) + "\","
                + "\"temperature\":0.3,"
                + "\"messages\":["
                + "{\"role\":\"system\",\"content\":\"" + SimpleJson.escape(systemPrompt) + "\"},"
                + "{\"role\":\"user\",\"content\":\"" + SimpleJson.escape(userPrompt) + "\"}"
                + "]}";

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(endpoint + "/chat/completions"))
                .timeout(Duration.ofSeconds(45))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + apiKey)
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();

        try {
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new DomainException("Delcom AI API mengembalikan status " + response.statusCode());
            }
            return extractMessageContent(response.body());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new DomainException("Permintaan ke Delcom AI API terinterupsi", e);
        } catch (IOException e) {
            throw new DomainException("Gagal menghubungi Delcom AI API: " + e.getMessage(), e);
        }
    }

    private String extractMessageContent(String responseBody) throws DomainException {
        Object parsed = parseJson(responseBody);
        if (!(parsed instanceof Map<?, ?> root)) {
            throw new DomainException("Respons Delcom AI bukan objek JSON");
        }
        if (!(root.get("choices") instanceof List<?> choices) || choices.isEmpty()) {
            throw new DomainException("Respons Delcom AI tidak memiliki choices");
        }
        if (!(choices.get(0) instanceof Map<?, ?> firstChoice)
                || !(firstChoice.get("message") instanceof Map<?, ?> message)) {
            throw new DomainException("Struktur message pada respons Delcom AI tidak valid");
        }
        Object content = message.get("content");
        if (content == null) {
            throw new DomainException("Konten respons Delcom AI kosong");
        }
        return content.toString();
    }

    private List<AiWasteRecommendation> parseRecommendations(String rawContent, WeatherCondition targetWeather)
            throws DomainException {
        String cleaned = stripCodeFences(rawContent);
        Object parsed = parseJson(cleaned);
        if (!(parsed instanceof List<?> rawList) || rawList.isEmpty()) {
            throw new DomainException("Format rekomendasi AI bukan JSON array yang valid");
        }

        List<AiWasteRecommendation> result = new ArrayList<>();
        for (Object item : rawList) {
            if (!(item instanceof Map<?, ?> obj)) {
                throw new DomainException("Item rekomendasi AI harus berupa objek JSON");
            }
            Object rawMenu = obj.get("menuName");
            Object rawPlan = obj.get("actionPlan");
            String menuName = rawMenu != null ? rawMenu.toString() : "Menu Kantin";
            FoodCategory category = parseEnum(FoodCategory.class, obj.get("category"), FoodCategory.MAKANAN_BERAT);
            MealSession session = parseEnum(MealSession.class, obj.get("mealSession"), MealSession.MAKAN_SIANG);
            int portions = Math.max(1, (int) Math.round(readNumber(obj.get("recommendedPortions"), 30.0)));
            double wastePct = Math.max(0.0, Math.min(100.0, readNumber(obj.get("predictedWastePercent"), 8.0)));
            long unitCost = Math.max(0L, Math.round(readNumber(obj.get("unitCostRp"), 10000.0)));
            String actionPlan = rawPlan != null ? rawPlan.toString() : "Sesuaikan porsi bertahap sesuai antrean.";

            result.add(new AiWasteRecommendation(
                    menuName, category, session, targetWeather, portions, wastePct, unitCost, actionPlan
            ));
        }
        return result;
    }

    private double readNumber(Object val, double fallback) {
        if (val instanceof Number number) {
            return number.doubleValue();
        }
        return fallback;
    }

    private String stripCodeFences(String content) {
        String trimmed = content.trim();
        int firstBracket = trimmed.indexOf('[');
        int lastBracket = trimmed.lastIndexOf(']');
        if (firstBracket >= 0 && lastBracket > firstBracket) {
            return trimmed.substring(firstBracket, lastBracket + 1);
        }
        return trimmed;
    }

    private <E extends Enum<E>> E parseEnum(Class<E> enumType, Object raw, E fallback) {
        if (raw == null) {
            return fallback;
        }
        try {
            return Enum.valueOf(enumType, raw.toString().trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return fallback;
        }
    }

    private void appendHistoryContext(StringBuilder sb, List<WasteRecord> history) {
        if (history.isEmpty()) {
            sb.append("Belum ada riwayat penjualan sebelumnya.");
            return;
        }
        sb.append("Riwayat terbaru: ");
        int limit = Math.min(8, history.size());
        for (int i = 0; i < limit; i++) {
            WasteRecord r = history.get(i);
            sb.append(String.format(
                    Locale.ROOT,
                    "[%s|%s|masak=%d|laku=%d|sisa=%.1f%%] ",
                    r.getMenuName(), r.getMealSession().name(),
                    r.getPreparedPortions(), r.getSoldPortions(), r.wastePercentage()
            ));
        }
    }

    private Object parseJson(String json) throws DomainException {
        try {
            return SimpleJson.parse(json);
        } catch (IllegalArgumentException e) {
            throw new DomainException("Format respons Delcom AI tidak valid: " + e.getMessage(), e);
        }
    }

    private String normalizeEndpoint(String raw) {
        if (raw == null || raw.isBlank()) {
            return "";
        }
        String trimmed = raw.trim();
        if (trimmed.endsWith("/")) {
            return trimmed.substring(0, trimmed.length() - 1);
        }
        return trimmed;
    }
}
