package com.messeflow.messeflowapi.expense.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ExpensePeriodSummary(Long exhibitionId, LocalDate periodStart, LocalDate periodEnd,
        BigDecimal confirmedExpenses, BigDecimal pendingConfirmationExpenses,
        BigDecimal pendingAllocationExpenses, boolean incomplete) { }
