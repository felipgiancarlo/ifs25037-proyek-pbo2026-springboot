package org.delcom.ifs25037springbootsmartcanteen.domain.entity;

public enum WasteRiskFilter {
    ALL("Semua Risiko", null),
    AMAN("Aman (< 10%)", WasteRiskLevel.AMAN),
    WASPADA("Waspada (10% - 25%)", WasteRiskLevel.WASPADA),
    TINGGI("Risiko Tinggi (> 25%)", WasteRiskLevel.TINGGI);

    private final String label;
    private final WasteRiskLevel target;

    WasteRiskFilter(String label, WasteRiskLevel target) {
        this.label = label;
        this.target = target;
    }

    public String label() {
        return label;
    }

    public boolean matches(WasteRiskLevel level) {
        return target == null || target == level;
    }
}
