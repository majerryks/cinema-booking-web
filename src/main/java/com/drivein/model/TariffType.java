package com.drivein.model;

public enum TariffType {
    STANDARD("Стандартний"),
    STUDENT("Студентський (-20%)"),
    VIP("VIP-місце (+30%)");

    private final String label;

    TariffType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
