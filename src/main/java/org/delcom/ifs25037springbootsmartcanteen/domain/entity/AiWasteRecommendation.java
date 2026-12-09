package org.delcom.ifs25037springbootsmartcanteen.domain.entity;

public record AiWasteRecommendation(
        String menuName,
        FoodCategory category,
        MealSession mealSession,
        WeatherCondition weatherCondition,
        int recommendedPortions,
        double predictedWastePercent,
        long unitCostRp,
        String actionPlan
) {
}
