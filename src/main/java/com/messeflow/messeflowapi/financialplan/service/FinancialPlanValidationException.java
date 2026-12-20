package com.messeflow.messeflowapi.financialplan.service;

import java.util.Map;

public class FinancialPlanValidationException extends RuntimeException{
    private final Map<String,String> fieldErrors;
    public FinancialPlanValidationException(String field,String message){super("Financial Plan validation failed");fieldErrors=Map.of(field,message);}
    public Map<String,String> getFieldErrors(){return fieldErrors;}
}
