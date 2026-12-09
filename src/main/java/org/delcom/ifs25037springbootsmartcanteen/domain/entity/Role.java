package org.delcom.ifs25037springbootsmartcanteen.domain.entity;

public enum Role {
    ADMIN("Koordinator Kantin"),
    USER("Pengelola Stan");

    private final String label;

    Role(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
