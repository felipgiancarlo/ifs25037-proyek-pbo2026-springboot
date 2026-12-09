package org.delcom.ifs25037springbootsmartcanteen.domain.entity;

public enum WeatherCondition {
    NORMAL("Hari Kuliah Normal", 1.00),
    CERAH_RAMAI("Cerah / Ramai Mahasiswa", 1.12),
    HUJAN_DERAS("Hujan Deras", 0.78),
    AKHIR_PEKAN_SEPI("Akhir Pekan / Libur Parsial", 0.65),
    ACARA_KAMPUS("Ada Acara / Seminar Kampus", 1.28);

    private final String label;
    private final double demandMultiplier;

    WeatherCondition(String label, double demandMultiplier) {
        this.label = label;
        this.demandMultiplier = demandMultiplier;
    }

    public String label() {
        return label;
    }

    public double demandMultiplier() {
        return demandMultiplier;
    }
}
