package org.delcom.ifs25037springbootsmartcanteen.domain.entity;

public enum MealSession {
    SARAPAN("Sarapan (06:30-10:00)"),
    MAKAN_SIANG("Makan Siang (11:00-14:30)"),
    MAKAN_MALAM("Makan Malam (17:00-20:30)");

    private final String label;

    MealSession(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
