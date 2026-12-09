package org.delcom.ifs25037springbootsmartcanteen.domain.entity;

public enum WasteRiskLevel {
    AMAN("Aman (< 10%)"),
    WASPADA("Waspada (10% - 25%)"),
    TINGGI("Risiko Tinggi (> 25%)");

    private final String label;

    WasteRiskLevel(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    public static WasteRiskLevel fromPercentage(double wastePercentage) {
        if (wastePercentage < 10.0) {
            return AMAN;
        }
        if (wastePercentage <= 25.0) {
            return WASPADA;
        }
        return TINGGI;
    }
}
