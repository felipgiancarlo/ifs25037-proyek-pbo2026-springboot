package org.delcom.ifs25037springbootsmartcanteen.domain.entity;

import java.util.Comparator;

public enum SortOption {
    NEWEST_FIRST("Terbaru",
            Comparator.comparing(WasteRecord::getRecordedDate, Comparator.reverseOrder())
                    .thenComparing(WasteRecord::getCreatedAt, Comparator.reverseOrder())
                    .thenComparing(WasteRecord::getId, Comparator.nullsLast(Comparator.reverseOrder()))),
    OLDEST_FIRST("Terlama",
            Comparator.comparing(WasteRecord::getRecordedDate)
                    .thenComparing(WasteRecord::getCreatedAt)
                    .thenComparing(WasteRecord::getId, Comparator.nullsLast(Comparator.naturalOrder()))),
    HIGHEST_WASTE_PERCENT("Persentase Sisa Tertinggi",
            Comparator.comparingDouble(WasteRecord::wastePercentage).reversed()
                    .thenComparing(WasteRecord::getRecordedDate, Comparator.reverseOrder())),
    HIGHEST_LOSS("Kerugian Terbesar",
            Comparator.comparingLong(WasteRecord::estimatedLossRp).reversed()
                    .thenComparing(WasteRecord::getRecordedDate, Comparator.reverseOrder())),
    MENU_NAME("Nama Menu (A-Z)",
            Comparator.comparing(r -> r.getMenuName().toLowerCase()));

    private final String label;
    private final Comparator<WasteRecord> comparator;

    SortOption(String label, Comparator<WasteRecord> comparator) {
        this.label = label;
        this.comparator = comparator;
    }

    public String label() {
        return label;
    }

    public Comparator<WasteRecord> comparator() {
        return comparator;
    }
}
