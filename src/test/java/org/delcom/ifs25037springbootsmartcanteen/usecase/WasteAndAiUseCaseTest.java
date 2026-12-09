package org.delcom.ifs25037springbootsmartcanteen.usecase;

import org.delcom.ifs25037springbootsmartcanteen.adapter.ai.InMemoryCanteenAiService;
import org.delcom.ifs25037springbootsmartcanteen.adapter.repository.WasteRecordRepository;
import org.delcom.ifs25037springbootsmartcanteen.domain.entity.AiWasteRecommendation;
import org.delcom.ifs25037springbootsmartcanteen.domain.entity.FoodCategory;
import org.delcom.ifs25037springbootsmartcanteen.domain.entity.MealSession;
import org.delcom.ifs25037springbootsmartcanteen.domain.entity.PortionForecast;
import org.delcom.ifs25037springbootsmartcanteen.domain.entity.SortOption;
import org.delcom.ifs25037springbootsmartcanteen.domain.entity.WasteRecord;
import org.delcom.ifs25037springbootsmartcanteen.domain.entity.WasteRiskFilter;
import org.delcom.ifs25037springbootsmartcanteen.domain.entity.WasteSummary;
import org.delcom.ifs25037springbootsmartcanteen.domain.entity.WeatherCondition;
import org.delcom.ifs25037springbootsmartcanteen.domain.exception.EntityNotFoundException;
import org.delcom.ifs25037springbootsmartcanteen.domain.exception.ValidationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WasteAndAiUseCaseTest {
    private WasteRecordRepository repository;
    private WasteUseCase wasteUseCase;
    private WasteAiUseCase wasteAiUseCase;

    @BeforeEach
    void setUp() {
        repository = new WasteRecordRepository();
        wasteUseCase = new WasteUseCase(repository);
        wasteAiUseCase = new WasteAiUseCase(new InMemoryCanteenAiService(), repository, wasteUseCase);
    }

    @Test
    void testCreateUpdateDeleteAndValidation() throws Exception {
        LocalDate d1 = LocalDate.of(2026, 11, 29);
        LocalDate d2 = LocalDate.of(2026, 11, 30);

        assertThrows(ValidationException.class, () -> wasteUseCase.createRecord(null, "Menu", FoodCategory.SNACK, MealSession.SARAPAN, WeatherCondition.NORMAL, d1, 10, 8, 1000, "", null));
        assertThrows(ValidationException.class, () -> wasteUseCase.createRecord(1, " ", FoodCategory.SNACK, MealSession.SARAPAN, WeatherCondition.NORMAL, d1, 10, 8, 1000, "", null));
        assertThrows(ValidationException.class, () -> wasteUseCase.createRecord(1, null, FoodCategory.SNACK, MealSession.SARAPAN, WeatherCondition.NORMAL, d1, 10, 8, 1000, "", null));
        assertThrows(ValidationException.class, () -> wasteUseCase.createRecord(1, "Menu", null, MealSession.SARAPAN, WeatherCondition.NORMAL, d1, 10, 8, 1000, "", null));
        assertThrows(ValidationException.class, () -> wasteUseCase.createRecord(1, "Menu", FoodCategory.SNACK, null, WeatherCondition.NORMAL, d1, 10, 8, 1000, "", null));
        assertThrows(ValidationException.class, () -> wasteUseCase.createRecord(1, "Menu", FoodCategory.SNACK, MealSession.SARAPAN, null, d1, 10, 8, 1000, "", null));
        assertThrows(ValidationException.class, () -> wasteUseCase.createRecord(1, "Menu", FoodCategory.SNACK, MealSession.SARAPAN, WeatherCondition.NORMAL, null, 10, 8, 1000, "", null));
        assertThrows(ValidationException.class, () -> wasteUseCase.createRecord(1, "Menu", FoodCategory.SNACK, MealSession.SARAPAN, WeatherCondition.NORMAL, d1, 0, 0, 1000, "", null));
        assertThrows(ValidationException.class, () -> wasteUseCase.createRecord(1, "Menu", FoodCategory.SNACK, MealSession.SARAPAN, WeatherCondition.NORMAL, d1, 10, -1, 1000, "", null));
        assertThrows(ValidationException.class, () -> wasteUseCase.createRecord(1, "Menu", FoodCategory.SNACK, MealSession.SARAPAN, WeatherCondition.NORMAL, d1, 10, 11, 1000, "", null));
        assertThrows(ValidationException.class, () -> wasteUseCase.createRecord(1, "Menu", FoodCategory.SNACK, MealSession.SARAPAN, WeatherCondition.NORMAL, d1, 10, 8, -500, "", null));

        WasteRecord first = wasteUseCase.createRecord(
                1, "Ayam Geprek", FoodCategory.MAKANAN_BERAT, MealSession.MAKAN_SIANG,
                WeatherCondition.NORMAL, d1, 50, 40, 10000L, null, " "
        );
        assertEquals("", first.getNotes());
        assertNull(first.getProofImagePath());

        // Different menu & different session in history exercises fallback branches in recommendation calculation
        wasteUseCase.createRecord(
                1, "Soto Ayam", FoodCategory.SAYURAN, MealSession.SARAPAN,
                WeatherCondition.CERAH_RAMAI, d1, 30, 28, 8000L, "Laris", "/uploads/soto.png"
        );
        WasteRecord second = wasteUseCase.createRecord(
                1, "Ayam Geprek", FoodCategory.MAKANAN_BERAT, MealSession.MAKAN_MALAM,
                WeatherCondition.HUJAN_DERAS, d2, 50, 25, 10000L, "Hujan sore", "/uploads/geprek.png"
        );

        // Update preserving existing image when null, and replacing when non-null
        WasteRecord updatedSameImg = wasteUseCase.updateRecord(
                1, second.getId(), "Ayam Geprek", FoodCategory.MAKANAN_BERAT, MealSession.MAKAN_SIANG,
                WeatherCondition.NORMAL, d2, 45, 42, 10000L, "   ", null
        );
        assertEquals("", updatedSameImg.getNotes());
        assertEquals("/uploads/geprek.png", updatedSameImg.getProofImagePath());

        WasteRecord updatedNewImg = wasteUseCase.updateRecord(
                1, second.getId(), "Ayam Geprek", FoodCategory.MAKANAN_BERAT, MealSession.MAKAN_SIANG,
                WeatherCondition.NORMAL, d2, 45, 43, 10000L, "Bagus", "/uploads/new.png"
        );
        assertEquals("/uploads/new.png", updatedNewImg.getProofImagePath());

        assertThrows(EntityNotFoundException.class, () -> wasteUseCase.getOwnedRecord(1, 9999));
        assertThrows(EntityNotFoundException.class, () -> wasteUseCase.getOwnedRecord(2, first.getId()));
        assertThrows(EntityNotFoundException.class, () -> wasteUseCase.deleteRecord(2, first.getId()));

        wasteUseCase.deleteRecord(1, first.getId());
        assertThrows(EntityNotFoundException.class, () -> wasteUseCase.getOwnedRecord(1, first.getId()));
    }

    @Test
    void testListSummarizeForecastAndCsv() throws Exception {
        WasteSummary emptySummary = wasteUseCase.summarize(null);
        assertEquals(0, emptySummary.totalRecords());
        assertEquals("-", emptySummary.topWastefulMenu());
        assertEquals(0, wasteUseCase.summarize(List.of()).totalRecords());

        LocalDate d1 = LocalDate.of(2026, 11, 28);
        LocalDate d2 = LocalDate.of(2026, 11, 29);
        LocalDate d3 = LocalDate.of(2026, 11, 30);

        wasteUseCase.createRecord(1, "Nasi Goreng", FoodCategory.MAKANAN_BERAT, MealSession.MAKAN_SIANG, WeatherCondition.NORMAL, d1, 60, 40, 10000L, "Sisa banyak", null);
        wasteUseCase.createRecord(1, "Nasi Goreng", FoodCategory.MAKANAN_BERAT, MealSession.SARAPAN, WeatherCondition.HUJAN_DERAS, d2, 40, 38, 10000L, "Pas", null);
        wasteUseCase.createRecord(1, "Es Teh", FoodCategory.MINUMAN, MealSession.MAKAN_SIANG, WeatherCondition.CERAH_RAMAI, d3, 50, 42, 3000L, "Ada \"promo\"", null);

        List<WasteRecord> allDefault = wasteUseCase.listRecords(1, null, null, null, null, null);
        assertEquals(3, allDefault.size());
        assertEquals("Es Teh", allDefault.get(0).getMenuName());

        List<WasteRecord> filtered = wasteUseCase.listRecords(
                1, "nasi", FoodCategory.MAKANAN_BERAT, MealSession.MAKAN_SIANG, WasteRiskFilter.TINGGI, SortOption.OLDEST_FIRST
        );
        assertEquals(1, filtered.size());

        List<WasteRecord> byCategoryOnly = wasteUseCase.listRecords(
                1, null, FoodCategory.MAKANAN_BERAT, null, null, null
        );
        assertEquals(2, byCategoryOnly.size());

        List<WasteRecord> byRiskMismatch = wasteUseCase.listRecords(
                1, null, FoodCategory.MAKANAN_BERAT, MealSession.MAKAN_SIANG, WasteRiskFilter.AMAN, null
        );
        assertEquals(0, byRiskMismatch.size());

        WasteSummary summary = wasteUseCase.summarize(allDefault);
        assertEquals(3, summary.totalRecords());
        assertEquals(150, summary.totalPreparedPortions());
        assertEquals(120, summary.totalSoldPortions());
        assertEquals(30, summary.totalLeftoverPortions());
        assertEquals(1, summary.highRiskCount());
        assertEquals("Nasi Goreng", summary.topWastefulMenu());

        assertThrows(ValidationException.class, () -> wasteUseCase.forecastNextPrep(1, " ", MealSession.SARAPAN, WeatherCondition.NORMAL));
        assertThrows(ValidationException.class, () -> wasteUseCase.forecastNextPrep(1, null, MealSession.SARAPAN, WeatherCondition.NORMAL));
        assertThrows(ValidationException.class, () -> wasteUseCase.forecastNextPrep(1, "Nasi Goreng", null, WeatherCondition.NORMAL));
        assertThrows(ValidationException.class, () -> wasteUseCase.forecastNextPrep(1, "Nasi Goreng", MealSession.SARAPAN, null));

        PortionForecast noHistory = wasteUseCase.forecastNextPrep(1, "Bakso Urat", MealSession.MAKAN_SIANG, WeatherCondition.HUJAN_DERAS);
        assertEquals(0, noHistory.sampleCount());
        assertEquals(23, noHistory.recommendedPortions());

        PortionForecast withHistory = wasteUseCase.forecastNextPrep(1, "Nasi Goreng", MealSession.MAKAN_SIANG, WeatherCondition.HUJAN_DERAS);
        assertEquals(2, withHistory.sampleCount());
        assertTrue(withHistory.recommendedPortions() >= 1);

        String csvNull = wasteUseCase.exportCsv(null);
        assertTrue(csvNull.startsWith("Tanggal,Menu"));

        WasteRecord recordWithNullNotes = new WasteRecord(
                99, 1, "=SUM(A1)", FoodCategory.MINUMAN, MealSession.SARAPAN,
                WeatherCondition.NORMAL, d1, 10, 9, 5000L, 10, null, null, d1.atStartOfDay()
        );
        WasteRecord recordWithPlusNote = new WasteRecord(
                100, 1, "Kopi", FoodCategory.MINUMAN, MealSession.SARAPAN,
                WeatherCondition.NORMAL, d1, 10, 9, 5000L, 10, "+cmd", null, d1.atStartOfDay()
        );
        String csv = wasteUseCase.exportCsv(List.of(allDefault.get(0), recordWithNullNotes, recordWithPlusNote));
        assertTrue(csv.contains("\"Ada \"\"promo\"\"\""));
        assertTrue(csv.contains("\"'=SUM(A1)\""));
        assertTrue(csv.contains("\"'+cmd\""));
    }

    @Test
    void testWasteAiUseCase() throws Exception {
        assertThrows(ValidationException.class, () -> wasteAiUseCase.generateAiPlan(1, null, WeatherCondition.NORMAL));
        assertThrows(ValidationException.class, () -> wasteAiUseCase.generateAiPlan(1, "  ", WeatherCondition.NORMAL));
        assertThrows(ValidationException.class, () -> wasteAiUseCase.analyzeHistoricalWaste(1));

        List<AiWasteRecommendation> plans = wasteAiUseCase.generateAiPlan(1, "Besok ada wisuda kampus", null);
        assertEquals(3, plans.size());

        List<AiWasteRecommendation> sunnyPlans = wasteAiUseCase.generateAiPlan(1, "Besok acara bazaar", WeatherCondition.CERAH_RAMAI);
        assertEquals(3, sunnyPlans.size());

        assertThrows(ValidationException.class, () -> wasteAiUseCase.saveGeneratedPlans(1, null, null));
        assertThrows(ValidationException.class, () -> wasteAiUseCase.saveGeneratedPlans(1, List.of(), null));

        List<WasteRecord> saved = wasteAiUseCase.saveGeneratedPlans(1, plans, null);
        assertEquals(3, saved.size());

        String insight = wasteAiUseCase.analyzeHistoricalWaste(1);
        assertTrue(insight.contains("Ringkasan Analisis SmartCanteen"));

        wasteAiUseCase.saveGeneratedPlans(1, plans, LocalDate.of(2026, 12, 2));
        assertEquals(6, repository.findByUserId(1).size());
    }

    @Test
    void testAiPromptLengthAndRateLimit() throws Exception {
        String tooLongPrompt = "a".repeat(501);
        assertThrows(ValidationException.class, () -> wasteAiUseCase.generateAiPlan(1, tooLongPrompt, WeatherCondition.NORMAL));

        AtomicReference<Instant> nowRef = new AtomicReference<>(Instant.parse("2026-12-09T02:00:00Z"));
        Clock mutableClock = new Clock() {
            @Override public ZoneId getZone() { return ZoneId.of("UTC"); }
            @Override public Clock withZone(ZoneId zone) { return this; }
            @Override public Instant instant() { return nowRef.get(); }
        };
        WasteAiUseCase timedAi = new WasteAiUseCase(new InMemoryCanteenAiService(), repository, wasteUseCase, mutableClock);

        for (int i = 0; i < 10; i++) {
            assertEquals(3, timedAi.generateAiPlan(1, "Skenario " + i, WeatherCondition.NORMAL).size());
        }
        assertThrows(ValidationException.class, () -> timedAi.generateAiPlan(1, "Ke-11", WeatherCondition.NORMAL));

        nowRef.set(nowRef.get().plusSeconds(61));
        assertEquals(3, timedAi.generateAiPlan(1, "Setelah jeda", WeatherCondition.NORMAL).size());
    }
}
