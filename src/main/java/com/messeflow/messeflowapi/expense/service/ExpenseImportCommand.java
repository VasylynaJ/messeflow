package com.messeflow.messeflowapi.expense.service;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Domain input for the future shared workbook import service; this is not an HTTP write DTO. */
public record ExpenseImportCommand(String exhibitionCode, String transactionId, String transactionType,
        String description, String category, BigDecimal amount, LocalDate serviceStartDate, LocalDate serviceEndDate,
        String customer, String partner, String supplier, String originalTransactionId, String correctionReason,
        String otherExplanation, String evidenceReferenceOrDescription) { }
