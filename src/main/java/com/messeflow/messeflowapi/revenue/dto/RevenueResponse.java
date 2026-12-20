package com.messeflow.messeflowapi.revenue.dto;

import com.messeflow.messeflowapi.revenue.entity.Revenue;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record RevenueResponse(Long id, Long exhibitionId, String exhibitionCode, String transactionId,
        String transactionType, String description, String category, BigDecimal amount,
        LocalDate serviceStartDate, LocalDate serviceEndDate, String customer, String partner,
        String supplier, String originalTransactionId, Long originalRevenueId, String correctionReason,
        String otherExplanation, String evidenceReferenceOrDescription, String status, boolean financialDataSynthetic,
        Instant createdAt, Instant confirmedAt) {
    public static RevenueResponse from(Revenue revenue) {
        return new RevenueResponse(revenue.getId(), revenue.getExhibition().getId(), revenue.getExhibition().getCode(),
                revenue.getTransactionId(), revenue.getTransactionType().name(), revenue.getDescription(),
                revenue.getCategory().label(), revenue.getAmount(), revenue.getServiceStartDate(),
                revenue.getServiceEndDate(), revenue.getCustomer(), revenue.getPartner(), revenue.getSupplier(),
                revenue.getOriginalTransactionId(), revenue.getOriginalRevenue() == null ? null : revenue.getOriginalRevenue().getId(),
                revenue.getCorrectionReason(), revenue.getOtherExplanation(), revenue.getEvidenceReferenceOrDescription(), revenue.getStatus().name(),
                revenue.isFinancialDataSynthetic(), revenue.getCreatedAt(), revenue.getConfirmedAt());
    }
}
