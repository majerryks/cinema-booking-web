package com.drivein.model;

public enum TicketStatus {
    RESERVED("Заброньовано"),
    PAID("Оплачено"),
    CANCELLED("Скасовано");

    private final String label;

    TicketStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public boolean isActive() {
        return this == RESERVED || this == PAID;
    }
}
