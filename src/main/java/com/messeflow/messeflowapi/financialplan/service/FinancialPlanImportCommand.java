package com.messeflow.messeflowapi.financialplan.service;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Input for the future controlled workbook import service; not an HTTP write DTO. */
public record FinancialPlanImportCommand(String exhibitionCode,String planId,BigDecimal plannedRevenue,
        BigDecimal plannedOperatingExpenses,LocalDate planPeriodStart,LocalDate planPeriodEnd){ }
