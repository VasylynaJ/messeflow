package com.messeflow.messeflowapi.expense.service;

import java.math.BigDecimal;
import java.time.LocalDate;

public record PeriodAllocationInput(LocalDate periodStart,LocalDate periodEnd,BigDecimal actualUseValue) { }
