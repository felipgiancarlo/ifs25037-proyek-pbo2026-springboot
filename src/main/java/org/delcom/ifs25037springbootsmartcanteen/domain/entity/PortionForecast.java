package org.delcom.ifs25037springbootsmartcanteen.domain.entity;

public record PortionForecast(
        String menuName,
        MealSession targetSession,
        WeatherCondition targetWeather,
        int sampleCount,
        double historicalAvgSold,
        double historicalAvgWastePct,
        int recommendedPortions,
        int expectedLeftoverPortions,
        long estimatedSavingsRp,
        String rationale
) {
}
