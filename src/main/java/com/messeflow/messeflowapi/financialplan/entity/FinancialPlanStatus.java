package com.messeflow.messeflowapi.financialplan.entity;

public enum FinancialPlanStatus {
    DRAFT("Draft"), APPROVED("Approved");
    private final String label;
    FinancialPlanStatus(String label){this.label=label;}
    public String label(){return label;}
}
