package com.messeflow.messeflowapi.revenue.service;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Domain input for the future controlled workbook import service; not an HTTP request DTO. */
public record RevenueImportCommand(
        String exhibitionCode, String transactionId, String transactionType, String description,
        String category, BigDecimal amount, LocalDate serviceStartDate, LocalDate serviceEndDate,
        String customer, String partner, String supplier, String originalTransactionId,
        String correctionReason, String otherExplanation, String evidenceReferenceOrDescription) { }
