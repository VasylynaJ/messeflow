package com.messeflow.messeflowapi.expense.entity;

import java.util.Set;

/** Current approved catalogue; values are strings in storage so the catalogue can be extended without a schema change. */
public final class ExpenseCategory {
    public static final String VENUE_FACILITIES = "Venue & Facilities";
    public static final String EQUIPMENT_INFRASTRUCTURE = "Equipment & Infrastructure";
    public static final String MARKETING_ADVERTISING = "Marketing & Advertising";
    public static final String PERSONNEL_SERVICES = "Personnel & Services";
    public static final String LOGISTICS_TRANSPORTATION = "Logistics & Transportation";
    public static final String IT_TECHNICAL_SERVICES = "IT & Technical Services";
    public static final String SECURITY_SAFETY = "Security & Safety";
    public static final String CLEANING_WASTE = "Cleaning & Waste Management";
    public static final String OTHER = "Other Exhibition Expenses";
    public static final Set<String> APPROVED = Set.of(VENUE_FACILITIES, EQUIPMENT_INFRASTRUCTURE,
            MARKETING_ADVERTISING, PERSONNEL_SERVICES, LOGISTICS_TRANSPORTATION, IT_TECHNICAL_SERVICES,
            SECURITY_SAFETY, CLEANING_WASTE, OTHER);
    private ExpenseCategory() { }
    public static boolean isApproved(String value) { return APPROVED.contains(value); }
}
