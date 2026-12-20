package com.messeflow.messeflowapi.revenue.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record RevenuePeriodSummary(Long exhibitionId, LocalDate periodStart, LocalDate periodEnd,
                                   BigDecimal confirmedRevenue, BigDecimal pendingRevenue,
                                   boolean incomplete) { }
