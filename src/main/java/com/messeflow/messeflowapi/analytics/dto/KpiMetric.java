package com.messeflow.messeflowapi.analytics.dto;
import java.math.BigDecimal;
public record KpiMetric(BigDecimal value, BigDecimal pendingConfirmationValue, BigDecimal pendingAllocationValue,
                        DataCompleteness completeness, String message) { }
