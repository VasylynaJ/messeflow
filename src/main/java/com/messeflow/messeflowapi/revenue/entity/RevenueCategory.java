package com.messeflow.messeflowapi.revenue.entity;

public enum RevenueCategory {
    EXHIBITION_SPACE_RENTAL("Exhibition Space Rental"), TICKET_SALES("Ticket Sales"),
    SPONSORSHIP("Sponsorship"), ADVERTISING("Advertising"),
    ADDITIONAL_SERVICES("Additional Services"), OTHER_EXHIBITION_REVENUE("Other Exhibition Revenue");

    private final String label;
    RevenueCategory(String label) { this.label = label; }
    public String label() { return label; }
    public static RevenueCategory fromLabel(String label) {
        for (RevenueCategory value : values()) if (value.label.equals(label)) return value;
        throw new IllegalArgumentException("Category must be one of the approved Revenue categories");
    }
}
