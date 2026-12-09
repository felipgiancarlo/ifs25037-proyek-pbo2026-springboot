package org.delcom.ifs25037springbootsmartcanteen.adapter.ai;

import org.delcom.ifs25037springbootsmartcanteen.domain.entity.AiWasteRecommendation;
import org.delcom.ifs25037springbootsmartcanteen.domain.entity.FoodCategory;
import org.delcom.ifs25037springbootsmartcanteen.domain.entity.MealSession;
import org.delcom.ifs25037springbootsmartcanteen.domain.entity.WasteRecord;
import org.delcom.ifs25037springbootsmartcanteen.domain.entity.WasteSummary;
import org.delcom.ifs25037springbootsmartcanteen.domain.entity.WeatherCondition;
import org.delcom.ifs25037springbootsmartcanteen.domain.repository.ICanteenAiService;

import java.util.List;
import java.util.Locale;

public class InMemoryCanteenAiService implements ICanteenAiService {
    @Override
    public List<AiWasteRecommendation> generatePredictionPlan(
            String scenarioPrompt,
            WeatherCondition targetWeather,
            List<WasteRecord> history
    ) {
        double mult = targetWeather.demandMultiplier();
        int baseHeavy = Math.max(10, (int) Math.round(45 * mult));
        int baseSnack = Math.max(10, (int) Math.round(35 * mult));
        int baseDrink = Math.max(10, (int) Math.round(50 * mult));

        return List.of(
                new AiWasteRecommendation(
                        "Nasi Ayam Geprek Sambal Matah",
                        FoodCategory.MAKANAN_BERAT,
                        MealSession.MAKAN_SIANG,
                        targetWeather,
                        baseHeavy,
                        6.5,
                        11000L,
                        "Masak dalam 2 kloter agar nasi & lauk tetap hangat saat jam istirahat."
                ),
                new AiWasteRecommendation(
                        "Soto Ayam Kuah Bening",
                        FoodCategory.SAYURAN,
                        MealSession.SARAPAN,
                        targetWeather,
                        baseSnack,
                        8.0,
                        9500L,
                        "Pisahkan kuah dan isian hingga dipesan untuk menjaga kualitas sisa stok."
                ),
                new AiWasteRecommendation(
                        "Es Teh Kampus & Lemon Tea",
                        FoodCategory.MINUMAN,
                        MealSession.MAKAN_SIANG,
                        targetWeather,
                        baseDrink,
                        4.0,
                        3000L,
                        "Seduh sirup teh bertahap jika cuaca berubah mendung."
                )
        );
    }

    @Override
    public String analyzeWasteInsights(List<WasteRecord> history, WasteSummary summary) {
        return String.format(
                Locale.ROOT,
                "Ringkasan Analisis SmartCanteen: Dari %d pencatatan (%d porsi dimasak, %d sisa / %.1f%% waste), "
                        + "estimasi kerugian mencapai Rp %d dengan menu paling boros '%s'. "
                        + "Rekomendasi: (1) Kurangi porsi awal menu risiko tinggi sebesar 15%%, "
                        + "(2) Terapkan promo bundling 30 menit sebelum sesi berakhir, "
                        + "(3) Sesuaikan produksi berdasarkan cuaca, "
                        + "(4) Masak lauk secara bertahap (two-batch cooking).",
                summary.totalRecords(),
                summary.totalPreparedPortions(),
                summary.totalLeftoverPortions(),
                summary.averageWastePercentage(),
                summary.totalEstimatedLossRp(),
                summary.topWastefulMenu()
        );
    }
}
