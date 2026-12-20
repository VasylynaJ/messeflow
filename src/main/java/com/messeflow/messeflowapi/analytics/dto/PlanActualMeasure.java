package com.messeflow.messeflowapi.analytics.dto;
import java.math.BigDecimal;
public record PlanActualMeasure(BigDecimal actual, BigDecimal planned, BigDecimal variance,
        BigDecimal percentageDeviation, String status, String direction, String message) { }
