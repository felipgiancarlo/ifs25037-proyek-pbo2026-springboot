package org.delcom.ifs25037springbootsmartcanteen.domain.entity;

public record WasteSummary(
        int totalRecords,
        int totalPreparedPortions,
        int totalSoldPortions,
        int totalLeftoverPortions,
        double averageWastePercentage,
        long totalEstimatedLossRp,
        int highRiskCount,
        String topWastefulMenu
) {
}
