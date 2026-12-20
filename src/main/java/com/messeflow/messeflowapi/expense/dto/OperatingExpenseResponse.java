package com.messeflow.messeflowapi.expense.dto;

import com.messeflow.messeflowapi.expense.entity.OperatingExpense;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record OperatingExpenseResponse(Long id, Long exhibitionId, String exhibitionCode, String transactionId,
        String transactionType, String description, String category, BigDecimal amount, LocalDate serviceStartDate,
        LocalDate serviceEndDate, String customer, String partner, String supplier, String originalTransactionId,
        Long originalExpenseId, String correctionReason, String otherExplanation, String evidenceReferenceOrDescription,
        String status, boolean financialDataSynthetic, Instant createdAt, Instant confirmedAt) {
    public static OperatingExpenseResponse from(OperatingExpense expense) {
        return new OperatingExpenseResponse(expense.getId(), expense.getExhibition().getId(), expense.getExhibition().getCode(),
                expense.getTransactionId(), expense.getTransactionType().name(), expense.getDescription(), expense.getCategory(),
                expense.getAmount(), expense.getServiceStartDate(), expense.getServiceEndDate(), expense.getCustomer(),
                expense.getPartner(), expense.getSupplier(), expense.getOriginalTransactionId(),
                expense.getOriginalExpense()==null?null:expense.getOriginalExpense().getId(), expense.getCorrectionReason(),
                expense.getOtherExplanation(), expense.getEvidenceReferenceOrDescription(), expense.getStatus().name(),
                expense.isFinancialDataSynthetic(), expense.getCreatedAt(), expense.getConfirmedAt());
    }
}
