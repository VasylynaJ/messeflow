package com.messeflow.messeflowapi.expense.service;

import java.util.Map;

public class ExpenseValidationException extends RuntimeException {
    private final Map<String,String> fieldErrors;
    public ExpenseValidationException(String field,String message){super("Operating Expense validation failed");fieldErrors=Map.of(field,message);}
    public Map<String,String> getFieldErrors(){return fieldErrors;}
}
