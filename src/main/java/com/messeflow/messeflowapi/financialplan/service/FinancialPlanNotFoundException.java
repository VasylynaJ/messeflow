package com.messeflow.messeflowapi.financialplan.service;

public class FinancialPlanNotFoundException extends RuntimeException{
    public FinancialPlanNotFoundException(Long id){super("Financial Plan with ID "+id+" was not found");}
}
