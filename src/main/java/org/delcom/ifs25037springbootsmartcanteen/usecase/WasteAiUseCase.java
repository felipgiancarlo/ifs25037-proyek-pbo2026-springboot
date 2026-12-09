package org.delcom.ifs25037springbootsmartcanteen.usecase;

import org.delcom.ifs25037springbootsmartcanteen.domain.entity.AiWasteRecommendation;
import org.delcom.ifs25037springbootsmartcanteen.domain.entity.WasteRecord;
import org.delcom.ifs25037springbootsmartcanteen.domain.entity.WasteSummary;
import org.delcom.ifs25037springbootsmartcanteen.domain.entity.WeatherCondition;
import org.delcom.ifs25037springbootsmartcanteen.domain.exception.DomainException;
import org.delcom.ifs25037springbootsmartcanteen.domain.exception.ValidationException;
import org.delcom.ifs25037springbootsmartcanteen.domain.repository.ICanteenAiService;
import org.delcom.ifs25037springbootsmartcanteen.domain.repository.IWasteRecordRepository;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class WasteAiUseCase {
    static final int MAX_PROMPT_LENGTH = 500;
    static final int MAX_REQUESTS_PER_MINUTE = 10;

    private final ICanteenAiService canteenAiService;
    private final IWasteRecordRepository wasteRecordRepository;
    private final WasteUseCase wasteUseCase;
    private final Clock clock;
    private final Map<Integer, Deque<Instant>> aiRequestHistory = new ConcurrentHashMap<>();

    public WasteAiUseCase(
            ICanteenAiService canteenAiService,
            IWasteRecordRepository wasteRecordRepository,
            WasteUseCase wasteUseCase
    ) {
        this(canteenAiService, wasteRecordRepository, wasteUseCase, Clock.systemUTC());
    }

    WasteAiUseCase(
            ICanteenAiService canteenAiService,
            IWasteRecordRepository wasteRecordRepository,
            WasteUseCase wasteUseCase,
            Clock clock
    ) {
        this.canteenAiService = canteenAiService;
        this.wasteRecordRepository = wasteRecordRepository;
        this.wasteUseCase = wasteUseCase;
        this.clock = clock;
    }

    public List<AiWasteRecommendation> generateAiPlan(
            Integer userId,
            String scenarioPrompt,
            WeatherCondition targetWeather
    ) throws DomainException {
        if (scenarioPrompt == null || scenarioPrompt.isBlank()) {
            throw new ValidationException("Deskripsi kondisi kantin besok wajib diisi");
        }
        String trimmedPrompt = scenarioPrompt.trim();
        if (trimmedPrompt.length() > MAX_PROMPT_LENGTH) {
            throw new ValidationException("Deskripsi kondisi kantin maksimal " + MAX_PROMPT_LENGTH + " karakter");
        }
        checkRateLimit(userId);
        WeatherCondition resolvedWeather = targetWeather == null ? WeatherCondition.NORMAL : targetWeather;
        List<WasteRecord> history = wasteRecordRepository.findByUserId(userId);
        return canteenAiService.generatePredictionPlan(trimmedPrompt, resolvedWeather, history);
    }

    public List<WasteRecord> saveGeneratedPlans(
            Integer userId,
            List<AiWasteRecommendation> selectedPlans,
            LocalDate targetDate
    ) throws ValidationException {
        if (selectedPlans == null || selectedPlans.isEmpty()) {
            throw new ValidationException("Pilih minimal satu hasil prediksi AI untuk disimpan");
        }
        LocalDate resolvedDate = targetDate == null ? LocalDate.now().plusDays(1) : targetDate;
        List<WasteRecord> saved = new ArrayList<>();
        for (AiWasteRecommendation plan : selectedPlans) {
            int prepared = Math.max(1, plan.recommendedPortions());
            double wasteRatio = Math.max(0.0, Math.min(80.0, plan.predictedWastePercent())) / 100.0;
            int estimatedSold = Math.max(0, Math.min(prepared, (int) Math.round(prepared * (1.0 - wasteRatio))));
            String note = "[Prediksi AI] " + plan.actionPlan();
            WasteRecord created = wasteUseCase.createRecord(
                    userId,
                    plan.menuName(),
                    plan.category(),
                    plan.mealSession(),
                    plan.weatherCondition(),
                    resolvedDate,
                    prepared,
                    estimatedSold,
                    plan.unitCostRp(),
                    note,
                    null
            );
            saved.add(created);
        }
        return saved;
    }

    public String analyzeHistoricalWaste(Integer userId) throws DomainException {
        List<WasteRecord> history = wasteRecordRepository.findByUserId(userId);
        if (history.isEmpty()) {
            throw new ValidationException("Belum ada data historis sisa makanan untuk dianalisis AI");
        }
        checkRateLimit(userId);
        WasteSummary summary = wasteUseCase.summarize(history);
        return canteenAiService.analyzeWasteInsights(history, summary);
    }

    private void checkRateLimit(Integer userId) throws ValidationException {
        Instant now = clock.instant();
        Instant cutoff = now.minusSeconds(60L);
        Deque<Instant> timestamps = aiRequestHistory.computeIfAbsent(userId, id -> new ArrayDeque<>());
        synchronized (timestamps) {
            while (!timestamps.isEmpty() && timestamps.peekFirst().isBefore(cutoff)) {
                timestamps.removeFirst();
            }
            if (timestamps.size() >= MAX_REQUESTS_PER_MINUTE) {
                throw new ValidationException("Batas permintaan AI tercapai (maksimal 10 kali per menit)");
            }
            timestamps.addLast(now);
        }
    }
}
