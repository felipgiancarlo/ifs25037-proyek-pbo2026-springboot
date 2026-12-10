package org.delcom.ifs25037springbootsmartcanteen.domain.entity;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Locale;

public class WasteRecord {
    private final Integer id;
    private final Integer userId;
    private final String menuName;
    private final FoodCategory category;
    private final MealSession mealSession;
    private final WeatherCondition weatherCondition;
    private final LocalDate recordedDate;
    private final int preparedPortions;
    private final int soldPortions;
    private final long unitCostRp;
    private final int recommendedNextPortions;
    private final String notes;
    private final String proofImagePath;
    private final LocalDateTime createdAt;

    @SuppressWarnings("java:S107") // entitas immutable: satu parameter per kolom tabel
    public WasteRecord(
            Integer id,
            Integer userId,
            String menuName,
            FoodCategory category,
            MealSession mealSession,
            WeatherCondition weatherCondition,
            LocalDate recordedDate,
            int preparedPortions,
            int soldPortions,
            long unitCostRp,
            int recommendedNextPortions,
            String notes,
            String proofImagePath,
            LocalDateTime createdAt
    ) {
        this.id = id;
        this.userId = userId;
        this.menuName = menuName;
        this.category = category;
        this.mealSession = mealSession;
        this.weatherCondition = weatherCondition;
        this.recordedDate = recordedDate;
        this.preparedPortions = preparedPortions;
        this.soldPortions = soldPortions;
        this.unitCostRp = unitCostRp;
        this.recommendedNextPortions = recommendedNextPortions;
        this.notes = notes;
        this.proofImagePath = proofImagePath;
        this.createdAt = createdAt;
    }

    public Integer getId() {
        return id;
    }

    public Integer getUserId() {
        return userId;
    }

    public String getMenuName() {
        return menuName;
    }

    public FoodCategory getCategory() {
        return category;
    }

    public MealSession getMealSession() {
        return mealSession;
    }

    public WeatherCondition getWeatherCondition() {
        return weatherCondition;
    }

    public LocalDate getRecordedDate() {
        return recordedDate;
    }

    public int getPreparedPortions() {
        return preparedPortions;
    }

    public int getSoldPortions() {
        return soldPortions;
    }

    public long getUnitCostRp() {
        return unitCostRp;
    }

    public int getRecommendedNextPortions() {
        return recommendedNextPortions;
    }

    public String getNotes() {
        return notes;
    }

    public String getProofImagePath() {
        return proofImagePath;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public int leftoverPortions() {
        return preparedPortions - soldPortions;
    }

    public double wastePercentage() {
        return (leftoverPortions() * 100.0) / preparedPortions;
    }

    public long estimatedLossRp() {
        return leftoverPortions() * unitCostRp;
    }

    public WasteRiskLevel riskLevel() {
        return WasteRiskLevel.fromPercentage(wastePercentage());
    }

    public boolean matchesQuery(String query) {
        if (query == null || query.isBlank()) {
            return true;
        }
        String q = query.trim().toLowerCase(Locale.ROOT);
        return menuName.toLowerCase(Locale.ROOT).contains(q)
                || category.label().toLowerCase(Locale.ROOT).contains(q)
                || mealSession.label().toLowerCase(Locale.ROOT).contains(q)
                || weatherCondition.label().toLowerCase(Locale.ROOT).contains(q)
                || (notes != null && notes.toLowerCase(Locale.ROOT).contains(q));
    }

    public WasteRecord withId(Integer newId) {
        return new WasteRecord(
                newId, userId, menuName, category, mealSession, weatherCondition,
                recordedDate, preparedPortions, soldPortions, unitCostRp,
                recommendedNextPortions, notes, proofImagePath, createdAt
        );
    }

    public WasteRecord withProofImagePath(String newProofImagePath) {
        return new WasteRecord(
                id, userId, menuName, category, mealSession, weatherCondition,
                recordedDate, preparedPortions, soldPortions, unitCostRp,
                recommendedNextPortions, notes, newProofImagePath, createdAt
        );
    }
}
