package org.delcom.ifs25037springbootsmartcanteen.adapter;

import org.delcom.ifs25037springbootsmartcanteen.adapter.ai.OpenAiCanteenService;
import org.delcom.ifs25037springbootsmartcanteen.adapter.ai.SimpleJson;
import org.delcom.ifs25037springbootsmartcanteen.adapter.presenter.WastePresenter;
import org.delcom.ifs25037springbootsmartcanteen.adapter.storage.FileStorage;
import org.delcom.ifs25037springbootsmartcanteen.domain.entity.AiWasteRecommendation;
import org.delcom.ifs25037springbootsmartcanteen.domain.entity.FoodCategory;
import org.delcom.ifs25037springbootsmartcanteen.domain.entity.MealSession;
import org.delcom.ifs25037springbootsmartcanteen.domain.entity.WasteRecord;
import org.delcom.ifs25037springbootsmartcanteen.domain.entity.WasteRiskLevel;
import org.delcom.ifs25037springbootsmartcanteen.domain.entity.WasteSummary;
import org.delcom.ifs25037springbootsmartcanteen.domain.entity.WeatherCondition;
import org.delcom.ifs25037springbootsmartcanteen.domain.exception.DomainException;
import org.delcom.ifs25037springbootsmartcanteen.domain.exception.ValidationException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLParameters;
import javax.net.ssl.SSLSession;
import java.io.IOException;
import java.net.Authenticator;
import java.net.CookieHandler;
import java.net.ProxySelector;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpHeaders;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AiAndStorageAndPresenterTest {

    @Test
    void testSimpleJsonAllPaths() {
        assertEquals("", SimpleJson.escape(null));
        assertEquals("a\\\\b\\\"c\\n\\r\\t", SimpleJson.escape("a\\b\"c\n\r\t"));

        assertThrows(IllegalArgumentException.class, () -> SimpleJson.parse(null));
        assertThrows(IllegalArgumentException.class, () -> SimpleJson.parse("   "));
        assertThrows(IllegalArgumentException.class, () -> SimpleJson.parse("{\"a\": "));
        assertThrows(IllegalArgumentException.class, () -> SimpleJson.parse("{} extra"));
        assertThrows(IllegalArgumentException.class, () -> SimpleJson.parse("{"));
        assertThrows(IllegalArgumentException.class, () -> SimpleJson.parse("{1:2}"));
        assertThrows(IllegalArgumentException.class, () -> SimpleJson.parse("{\"a\" 1}"));
        assertThrows(IllegalArgumentException.class, () -> SimpleJson.parse("{\"a\":1"));
        assertThrows(IllegalArgumentException.class, () -> SimpleJson.parse("{\"a\":1 \"b\":2}"));
        assertThrows(IllegalArgumentException.class, () -> SimpleJson.parse("["));
        assertThrows(IllegalArgumentException.class, () -> SimpleJson.parse("[1"));
        assertThrows(IllegalArgumentException.class, () -> SimpleJson.parse("[1 2]"));
        assertThrows(IllegalArgumentException.class, () -> SimpleJson.parse("\"unclosed"));
        assertThrows(IllegalArgumentException.class, () -> SimpleJson.parse("\"\\"));
        assertThrows(IllegalArgumentException.class, () -> SimpleJson.parse("\"\\u12\""));
        assertThrows(IllegalArgumentException.class, () -> SimpleJson.parse("\"\\uZZZZ\""));
        assertThrows(IllegalArgumentException.class, () -> SimpleJson.parse("tru"));
        assertThrows(IllegalArgumentException.class, () -> SimpleJson.parse("fals"));
        assertThrows(IllegalArgumentException.class, () -> SimpleJson.parse("nul"));
        assertThrows(IllegalArgumentException.class, () -> SimpleJson.parse("bad"));

        assertEquals(Map.of(), SimpleJson.parse("{}"));
        assertEquals(List.of(), SimpleJson.parse("[]"));

        @SuppressWarnings("unchecked")
        Map<String, Object> parsed = (Map<String, Object>) SimpleJson.parse(
                "{\"ok\":true,\"no\":false,\"nil\":null,\"num\":-1.5e+2,\"txt\":\"hi\\n\\r\\t\\b\\f\\\\x \\u00b110\\u201315% \\u2192 \\u22648%\",\"arr\":[1,2]}"
        );
        assertEquals(Boolean.TRUE, parsed.get("ok"));
        assertEquals(Boolean.FALSE, parsed.get("no"));
        assertNull(parsed.get("nil"));
        assertEquals(-150.0, (Double) parsed.get("num"), 0.001);
        assertEquals("hi\n\r\t\b\f\\x \u00b110\u201315% \u2192 \u22648%", parsed.get("txt"));
        assertEquals(2, ((List<?>) parsed.get("arr")).size());
    }

    @Test
    void testOpenAiCanteenService() throws Exception {
        OpenAiCanteenService defaultClientService = new OpenAiCanteenService("https://delcom.org/api/v1/", "", null);
        assertThrows(ValidationException.class, () -> defaultClientService.generatePredictionPlan("test", WeatherCondition.NORMAL, List.of()));

        OpenAiCanteenService blankEndpoint = new OpenAiCanteenService(" ", "key", " ");
        assertThrows(ValidationException.class, () -> blankEndpoint.generatePredictionPlan("test", WeatherCondition.NORMAL, List.of()));

        OpenAiCanteenService nullEndpoint = new OpenAiCanteenService(null, null, "model");
        assertThrows(ValidationException.class, () -> nullEndpoint.analyzeWasteInsights(List.of(), new WasteSummary(0, 0, 0, 0, 0, 0, 0, "-")));

        OpenAiCanteenService placeholderKey = new OpenAiCanteenService("https://delcom.org/api/v1", "your-delcom-api-key-here", "model");
        assertThrows(ValidationException.class, () -> placeholderKey.analyzeWasteInsights(List.of(), new WasteSummary(0, 0, 0, 0, 0, 0, 0, "-")));

        OpenAiCanteenService badProtocol = new OpenAiCanteenService("ftp://delcom.org/api/v1", "real-key", "model");
        assertThrows(ValidationException.class, () -> badProtocol.generatePredictionPlan("test", WeatherCondition.NORMAL, List.of()));

        OpenAiCanteenService httpProtocol = new OpenAiCanteenService(
                "http://localhost:8080/api/v1", "real-key", "model",
                new StubHttpClient(200, "{\"choices\":[{\"message\":{\"content\":\"OK\"}}]}", null)
        );
        assertEquals("OK", httpProtocol.analyzeWasteInsights(List.of(), new WasteSummary(0, 0, 0, 0, 0, 0, 0, "-")));

        String validPlanResponse = """
                {
                  "choices": [
                    {
                      "message": {
                        "content": "```json\\n[{\\"menuName\\":\\"Nasi Uduk\\",\\"category\\":\\"MAKANAN_BERAT\\",\\"mealSession\\":\\"SARAPAN\\",\\"recommendedPortions\\":40,\\"predictedWastePercent\\":5.5,\\"unitCostRp\\":9000,\\"actionPlan\\":\\"Masak 2 kloter\\"},{\\"menuName\\":\\"Bakwan\\",\\"category\\":\\"UNKNOWN\\",\\"mealSession\\":null,\\"recommendedPortions\\":25,\\"predictedWastePercent\\":7.0,\\"unitCostRp\\":2000,\\"actionPlan\\":\\"Goreng bertahap\\"}]\\n```"
                      }
                    }
                  ]
                }
                """;
        OpenAiCanteenService successService = new OpenAiCanteenService(
                "https://delcom.org/api/v1",
                "real-key",
                "delcom-gpt",
                new StubHttpClient(200, validPlanResponse, null)
        );

        List<WasteRecord> bigHistory = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            bigHistory.add(new WasteRecord(
                    i + 1, 1, "Menu " + i, FoodCategory.MAKANAN_BERAT,
                    MealSession.MAKAN_SIANG, WeatherCondition.NORMAL, LocalDate.of(2026, 12, 1),
                    30, 25, 8000L, 26, "", null, LocalDateTime.now()
            ));
        }

        List<AiWasteRecommendation> recs = successService.generatePredictionPlan("Besok normal", WeatherCondition.CERAH_RAMAI, bigHistory);
        assertEquals(2, recs.size());
        assertEquals("Nasi Uduk", recs.get(0).menuName());
        assertEquals(FoodCategory.MAKANAN_BERAT, recs.get(1).category());
        assertEquals(MealSession.MAKAN_SIANG, recs.get(1).mealSession());

        OpenAiCanteenService insightService = new OpenAiCanteenService(
                "https://delcom.org/api/v1/",
                "real-key",
                "delcom-gpt",
                new StubHttpClient(200, "{\"choices\":[{\"message\":{\"content\":\"## Ringkasan\\n**Saran:** Kurangi porsi \\u00b110\\u201315%.\"}}]}", null)
        );
        String insight = insightService.analyzeWasteInsights(List.of(), new WasteSummary(1, 30, 25, 5, 16.7, 40000L, 0, "Menu 0"));
        assertEquals("Ringkasan\nSaran: Kurangi porsi ±10–15%.", insight);

        // Error and edge-case responses
        assertThrows(DomainException.class, () -> new OpenAiCanteenService(
                "https://delcom.org/api/v1", "k", "m", new StubHttpClient(500, "err", null)
        ).generatePredictionPlan("p", WeatherCondition.NORMAL, List.of()));

        assertThrows(DomainException.class, () -> new OpenAiCanteenService(
                "https://delcom.org/api/v1", "k", "m", new StubHttpClient(199, "err", null)
        ).generatePredictionPlan("p", WeatherCondition.NORMAL, List.of()));

        assertThrows(DomainException.class, () -> new OpenAiCanteenService(
                "https://delcom.org/api/v1", "k", "m", new StubHttpClient(200, "{}", null)
        ).generatePredictionPlan("p", WeatherCondition.NORMAL, List.of()));

        assertThrows(DomainException.class, () -> new OpenAiCanteenService(
                "https://delcom.org/api/v1", "k", "m", new StubHttpClient(200, "{\"choices\":[]}", null)
        ).generatePredictionPlan("p", WeatherCondition.NORMAL, List.of()));

        assertThrows(DomainException.class, () -> new OpenAiCanteenService(
                "https://delcom.org/api/v1", "k", "m", new StubHttpClient(200, "{\"choices\":[{\"message\":{\"content\":null}}]}", null)
        ).generatePredictionPlan("p", WeatherCondition.NORMAL, List.of()));

        assertThrows(DomainException.class, () -> new OpenAiCanteenService(
                "https://delcom.org/api/v1", "k", "m", new StubHttpClient(200, "{\"choices\":[{\"message\":{\"content\":\"{}\"}}]}", null)
        ).generatePredictionPlan("p", WeatherCondition.NORMAL, List.of()));

        assertThrows(DomainException.class, () -> new OpenAiCanteenService(
                "https://delcom.org/api/v1", "k", "m", new StubHttpClient(200, "{\"choices\":[{\"message\":{\"content\":\"[]\"}}]}", null)
        ).generatePredictionPlan("p", WeatherCondition.NORMAL, List.of()));

        assertThrows(DomainException.class, () -> new OpenAiCanteenService(
                "https://delcom.org/api/v1", "k", "m", new StubHttpClient(200, "{\"choices\":[{\"message\":{\"content\":\"[\"}}]}", null)
        ).generatePredictionPlan("p", WeatherCondition.NORMAL, List.of()));

        assertThrows(DomainException.class, () -> new OpenAiCanteenService(
                "https://delcom.org/api/v1", "k", "m", new StubHttpClient(200, "[]", null)
        ).generatePredictionPlan("p", WeatherCondition.NORMAL, List.of()));

        assertThrows(DomainException.class, () -> new OpenAiCanteenService(
                "https://delcom.org/api/v1", "k", "m", new StubHttpClient(200, "{\"choices\":\"bad\"}", null)
        ).generatePredictionPlan("p", WeatherCondition.NORMAL, List.of()));

        assertThrows(DomainException.class, () -> new OpenAiCanteenService(
                "https://delcom.org/api/v1", "k", "m", new StubHttpClient(200, "{\"choices\":[\"bad\"]}", null)
        ).generatePredictionPlan("p", WeatherCondition.NORMAL, List.of()));

        assertThrows(DomainException.class, () -> new OpenAiCanteenService(
                "https://delcom.org/api/v1", "k", "m", new StubHttpClient(200, "{\"choices\":[{\"message\":\"bad\"}]}", null)
        ).generatePredictionPlan("p", WeatherCondition.NORMAL, List.of()));

        assertThrows(DomainException.class, () -> new OpenAiCanteenService(
                "https://delcom.org/api/v1", "k", "m", new StubHttpClient(200, "{\"choices\":[{\"message\":{\"content\":\"[\\\"bad\\\"]\"}}]}", null)
        ).generatePredictionPlan("p", WeatherCondition.NORMAL, List.of()));

        String fallbackFieldsJson = "{\"choices\":[{\"message\":{\"content\":\"[{\\\"recommendedPortions\\\":\\\"bad\\\",\\\"predictedWastePercent\\\":null,\\\"unitCostRp\\\":\\\"free\\\"}]\"}}]}";
        List<AiWasteRecommendation> fallbackRecs = new OpenAiCanteenService(
                "https://delcom.org/api/v1", "k", "m", new StubHttpClient(200, fallbackFieldsJson, null)
        ).generatePredictionPlan("p", WeatherCondition.NORMAL, List.of());
        assertEquals("Menu Kantin", fallbackRecs.get(0).menuName());
        assertEquals(30, fallbackRecs.get(0).recommendedPortions());

        assertThrows(DomainException.class, () -> new OpenAiCanteenService(
                "https://delcom.org/api/v1", "k", "m", new StubHttpClient(0, "", new IOException("timeout"))
        ).generatePredictionPlan("p", WeatherCondition.NORMAL, List.of()));

        assertThrows(DomainException.class, () -> new OpenAiCanteenService(
                "https://delcom.org/api/v1", "k", "m", new StubHttpClient(0, "", new InterruptedException("stop"))
        ).generatePredictionPlan("p", WeatherCondition.NORMAL, List.of()));
        // Reset the thread interrupt status left behind by the simulated interruption
        Thread.interrupted();
    }

    @Test
    void testFileStorageAndPresenter(@TempDir Path tempDir) throws Exception {
        FileStorage storage = new FileStorage(tempDir.toString());
        assertEquals(tempDir.toAbsolutePath().normalize(), storage.getBaseDir());

        byte[] pngBytes = new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0x00};
        byte[] jpgBytes = new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 0x00};
        byte[] webpBytes = new byte[]{'R', 'I', 'F', 'F', 0, 0, 0, 0, 'W', 'E', 'B', 'P', 0};
        byte[] riffNotWebp = new byte[]{'R', 'I', 'F', 'F', 0, 0, 0, 0, 'A', 'V', 'I', ' ', 0};

        assertThrows(ValidationException.class, () -> storage.save("proof", "a.png", null));
        assertThrows(ValidationException.class, () -> storage.save("proof", "a.png", new byte[0]));
        assertThrows(ValidationException.class, () -> storage.save("proof", "a.png", new byte[FileStorage.MAX_FILE_SIZE_BYTES + 1]));
        assertThrows(ValidationException.class, () -> storage.save(null, "a.png", pngBytes));
        assertThrows(ValidationException.class, () -> storage.save("../evil", "a.png", pngBytes));
        assertThrows(ValidationException.class, () -> storage.save("proof", "evil.html", pngBytes));
        assertThrows(ValidationException.class, () -> storage.save("proof", "a.png", new byte[]{1, 2}));
        assertThrows(ValidationException.class, () -> storage.save("proof", "a.png", new byte[12]));
        assertThrows(ValidationException.class, () -> storage.save("proof", "a.webp", riffNotWebp));

        String p1 = storage.save("proof", null, pngBytes);
        String p2 = storage.save("proof", " ", pngBytes);
        String p3 = storage.save("proof", "noext", pngBytes);
        String p4 = storage.save("proof", "trailing.", pngBytes);
        String p5 = storage.save("proof", "foto.JPG", jpgBytes);
        String p6 = storage.save("proof", "foto.webp", webpBytes);

        assertTrue(p1.endsWith(".png"));
        assertTrue(p2.endsWith(".png"));
        assertTrue(p3.endsWith(".png"));
        assertTrue(p4.endsWith(".png"));
        assertTrue(p5.endsWith(".jpg"));
        assertTrue(p6.endsWith(".webp"));

        // Safe delete coverage
        storage.deleteIfExists(null);
        storage.deleteIfExists("/other/file.png");
        storage.deleteIfExists("/uploads/../../outside.png");
        storage.deleteIfExists(p5);
        assertFalse(Files.exists(tempDir.resolve(p5.substring("/uploads/".length()))));

        Path nonEmptyDir = tempDir.resolve("nonempty");
        Files.createDirectories(nonEmptyDir);
        Files.writeString(nonEmptyDir.resolve("child.txt"), "keep", StandardCharsets.UTF_8);
        storage.deleteIfExists("/uploads/nonempty");

        // Trigger IOException by using a regular file as uploadDir
        Path blockerFile = tempDir.resolve("blocker-file");
        Files.writeString(blockerFile, "not a dir");
        FileStorage brokenStorage = new FileStorage(blockerFile.toString());
        assertThrows(ValidationException.class, () -> brokenStorage.save("sub", "a.png", pngBytes));

        WastePresenter presenter = new WastePresenter();
        assertEquals("Rp 1,000,000.00", presenter.formatRupiah(1_000_000L));
        assertEquals("45 porsi", presenter.formatPortions(45));
        assertTrue(presenter.formatPercent(12.5).contains("12"));
        assertEquals("-", presenter.formatDate(null));
        assertTrue(presenter.formatDate(LocalDate.of(2026, 12, 1)).contains("2026"));
        assertEquals("badge-risk-aman", presenter.riskBadgeClass(WasteRiskLevel.AMAN));
        assertEquals("badge-risk-waspada", presenter.riskBadgeClass(WasteRiskLevel.WASPADA));
        assertEquals("badge-risk-tinggi", presenter.riskBadgeClass(WasteRiskLevel.TINGGI));
        assertEquals("smartcanteen-waste-report-2026-12-01.csv", presenter.csvFileName(LocalDate.of(2026, 12, 1)));
    }

    private static final class StubHttpClient extends HttpClient {
        private final int status;
        private final String body;
        private final Exception failure;

        StubHttpClient(int status, String body, Exception failure) {
            this.status = status;
            this.body = body;
            this.failure = failure;
        }

        @Override
        @SuppressWarnings("unchecked")
        public <T> HttpResponse<T> send(HttpRequest request, HttpResponse.BodyHandler<T> responseBodyHandler)
                throws IOException, InterruptedException {
            if (failure instanceof IOException io) {
                throw io;
            }
            if (failure instanceof InterruptedException ie) {
                throw ie;
            }
            return (HttpResponse<T>) new HttpResponse<String>() {
                @Override public int statusCode() { return status; }
                @Override public HttpRequest request() { return request; }
                @Override public Optional<HttpResponse<String>> previousResponse() { return Optional.empty(); }
                @Override public HttpHeaders headers() { return HttpHeaders.of(Map.of(), (a, b) -> true); }
                @Override public String body() { return body; }
                @Override public Optional<SSLSession> sslSession() { return Optional.empty(); }
                @Override public URI uri() { return request.uri(); }
                @Override public Version version() { return Version.HTTP_1_1; }
            };
        }

        @Override public <T> CompletableFuture<HttpResponse<T>> sendAsync(HttpRequest r, HttpResponse.BodyHandler<T> h) { return null; }
        @Override public <T> CompletableFuture<HttpResponse<T>> sendAsync(HttpRequest r, HttpResponse.BodyHandler<T> h, HttpResponse.PushPromiseHandler<T> p) { return null; }
        @Override public Optional<CookieHandler> cookieHandler() { return Optional.empty(); }
        @Override public Optional<Duration> connectTimeout() { return Optional.empty(); }
        @Override public Redirect followRedirects() { return Redirect.NEVER; }
        @Override public Optional<ProxySelector> proxy() { return Optional.empty(); }
        @Override public SSLContext sslContext() { return null; }
        @Override public SSLParameters sslParameters() { return null; }
        @Override public Optional<Authenticator> authenticator() { return Optional.empty(); }
        @Override public Version version() { return Version.HTTP_1_1; }
        @Override public Optional<Executor> executor() { return Optional.empty(); }
    }
}
