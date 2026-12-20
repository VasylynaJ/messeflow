package com.messeflow.messeflowapi.revenue.service;

import java.util.Map;

public class RevenueValidationException extends RuntimeException {
    private final Map<String, String> fieldErrors;
    public RevenueValidationException(String field, String message) {
        super("Revenue validation failed"); this.fieldErrors = Map.of(field, message);
    }
    public Map<String, String> getFieldErrors() { return fieldErrors; }
}
