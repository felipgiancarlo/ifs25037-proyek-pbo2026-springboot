package org.delcom.ifs25037springbootsmartcanteen.domain.entity;

public enum FoodCategory {
    MAKANAN_BERAT("Makanan Berat"),
    LAUK_PAUK("Lauk Pauk"),
    SAYURAN("Sayuran & Kuah"),
    MINUMAN("Minuman"),
    SNACK("Camilan & Kue");

    private final String label;

    FoodCategory(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
