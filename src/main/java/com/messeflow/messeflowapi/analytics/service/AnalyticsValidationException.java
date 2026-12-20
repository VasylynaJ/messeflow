package com.messeflow.messeflowapi.analytics.service;
public class AnalyticsValidationException extends RuntimeException {
    private final String field;
    public AnalyticsValidationException(String field,String message){super(message);this.field=field;}
    public String getField(){return field;}
}
