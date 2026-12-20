package com.messeflow.messeflowapi.revenue.service;

import com.messeflow.messeflowapi.exhibition.entity.Exhibition;
import com.messeflow.messeflowapi.exhibition.catalogue.SupportedExhibitions;
import com.messeflow.messeflowapi.exhibition.repository.ExhibitionRepository;
import com.messeflow.messeflowapi.revenue.dto.RevenuePeriodSummary;
import com.messeflow.messeflowapi.revenue.dto.RevenueResponse;
import com.messeflow.messeflowapi.revenue.entity.*;
import com.messeflow.messeflowapi.revenue.repository.RevenueRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Instant;
import java.util.*;

@Service
@Transactional(readOnly = true)
public class RevenueService {
    private final RevenueRepository revenues;
    private final ExhibitionRepository exhibitions;
    public RevenueService(RevenueRepository revenues, ExhibitionRepository exhibitions) {
        this.revenues = revenues; this.exhibitions = exhibitions;
    }

    public List<RevenueResponse> findByExhibition(Long exhibitionId) {
        requireExhibition(exhibitionId);
        return revenues.findAllByExhibition_IdOrderById(exhibitionId).stream().map(RevenueResponse::from).toList();
    }

    public RevenueResponse findById(Long id) {
        return revenues.findById(id).map(RevenueResponse::from).orElseThrow(() -> new RevenueNotFoundException(id));
    }

    /** Totals are assigned only when the complete service interval is within the selected period.
     * Overlapping pending rows remain separate; confirmed rows crossing boundaries mark the period incomplete. */
    public RevenuePeriodSummary summarize(Long exhibitionId, LocalDate start, LocalDate end) {
        requireExhibition(exhibitionId);
        if (start == null || end == null || end.isBefore(start))
            throw new RevenueValidationException("period", "periodStart and periodEnd are required and periodEnd must not precede periodStart");
        BigDecimal confirmed = BigDecimal.ZERO.setScale(2), pending = BigDecimal.ZERO.setScale(2);
        int confirmedCount = 0, pendingCount = 0;
        boolean incomplete = false;
        for (Revenue row : revenues.findAllByExhibition_IdOrderById(exhibitionId)) {
            LocalDate effectiveStart = row.getServiceStartDate(), effectiveEnd = row.getServiceEndDate();
            if ((row.getTransactionType() == RevenueTransactionType.Refund || row.getTransactionType() == RevenueTransactionType.Correction)
                    && row.getOriginalRevenue() != null) {
                effectiveStart = row.getOriginalRevenue().getServiceStartDate();
                effectiveEnd = row.getOriginalRevenue().getServiceEndDate();
            }
            if (effectiveStart.isAfter(end) || effectiveEnd.isBefore(start)) continue;
            boolean contained = !effectiveStart.isBefore(start) && !effectiveEnd.isAfter(end);
            if (row.getStatus() == RevenueStatus.CONFIRMED_ELIGIBLE && contained) { confirmed = confirmed.add(row.getAmount()); confirmedCount++; }
            else { incomplete = true; if (row.getStatus() != RevenueStatus.CONFIRMED_ELIGIBLE) { pending = pending.add(row.getAmount()); pendingCount++; } }
        }
        return new RevenuePeriodSummary(exhibitionId, start, end, confirmedCount == 0 ? null : confirmed,
                pendingCount == 0 ? null : pending, incomplete);
    }

    /** Called by the future controlled workbook import service, never exposed as an HTTP write route. */
    @Transactional
    public RevenueResponse recordImported(RevenueImportCommand command, RevenueStatus initialStatus) {
        if (command == null) throw new RevenueValidationException("request", "Revenue import data is required");
        if (initialStatus == null) throw new RevenueValidationException("status", "Initial recognition status is required");
        String exhibitionCode = trim(command.exhibitionCode());
        if (!SupportedExhibitions.containsCode(exhibitionCode))
            throw new RevenueValidationException("exhibitionCode", "Unknown Exhibition code");
        Exhibition exhibition = exhibitions.findByCode(exhibitionCode)
                .orElseThrow(() -> new RevenueValidationException("exhibitionCode", "Unknown Exhibition code"));
        String transactionId = required(command.transactionId(), "transactionId", 1, Integer.MAX_VALUE);
        String key = normalizeId(transactionId);
        if (revenues.findByExhibition_IdAndTransactionIdKey(exhibition.getId(), key).isPresent())
            throw new RevenueValidationException("transactionId", "Transaction ID already exists for this Exhibition");
        RevenueTransactionType type;
        try { type = RevenueTransactionType.valueOf(required(command.transactionType(), "transactionType", 1, 20)); }
        catch (IllegalArgumentException ex) { throw new RevenueValidationException("transactionType", "Transaction Type must be Standard, Refund, Correction, or Other"); }
        if (initialStatus == RevenueStatus.PENDING_CLOSED_PERIOD_REVIEW
                && type != RevenueTransactionType.Refund && type != RevenueTransactionType.Correction)
            throw new RevenueValidationException("status", "Closed-period review applies only to Refund or Correction");
        RevenueCategory category;
        try { category = RevenueCategory.fromLabel(required(command.category(), "category", 1, 50)); }
        catch (IllegalArgumentException ex) { throw new RevenueValidationException("category", "Category must use an approved Revenue category"); }
        String description = required(command.description(), "description", 1, 500);
        BigDecimal amount = command.amount();
        if (amount == null) throw new RevenueValidationException("amount", "Amount is required");
        if (amount.scale() > 2) throw new RevenueValidationException("amount", "Amount may have at most two decimal places");
        boolean adjustment = type == RevenueTransactionType.Refund || type == RevenueTransactionType.Correction;
        if (amount.signum() == 0 || (!adjustment && amount.signum() < 0))
            throw new RevenueValidationException("amount", adjustment ? "Refund and Correction amounts cannot be zero" : "Standard and Other amounts must be positive");
        if (command.serviceStartDate() == null) throw new RevenueValidationException("serviceStartDate", "Service Start Date is required");
        if (command.serviceEndDate() == null) throw new RevenueValidationException("serviceEndDate", "Service End Date is required");
        if (command.serviceEndDate().isBefore(command.serviceStartDate())) throw new RevenueValidationException("serviceEndDate", "Service End Date cannot precede Service Start Date");
        String customer = optional(command.customer(), "customer", 150), partner = optional(command.partner(), "partner", 150), supplier = optional(command.supplier(), "supplier", 150);
        String otherExplanation = optional(command.otherExplanation(), "otherExplanation", 250);
        if ((type == RevenueTransactionType.Other || category == RevenueCategory.OTHER_EXHIBITION_REVENUE)
                && (otherExplanation == null || otherExplanation.isBlank()))
            throw new RevenueValidationException("otherExplanation", "Other Explanation is required for Other transactions or category");
        String originalId = optionalUnbounded(command.originalTransactionId());
        String reason = optionalUnbounded(command.correctionReason());
        Revenue original = null;
        if (adjustment) {
            if (originalId == null || originalId.isBlank()) throw new RevenueValidationException("originalTransactionId", "Original Transaction ID is required for Refund and Correction");
            if (reason == null || reason.isBlank()) throw new RevenueValidationException("correctionReason", "Correction Reason must not be blank");
            original = revenues.findByExhibition_IdAndTransactionIdKey(exhibition.getId(), normalizeId(originalId))
                    .orElseThrow(() -> new RevenueValidationException("originalTransactionId", "Original transaction must exist in the same Exhibition"));
        }
        Revenue entity = new Revenue(exhibition, transactionId, key, type, description, category, amount.setScale(2),
                command.serviceStartDate(), command.serviceEndDate(), customer, partner, supplier,
                originalId, original, reason, otherExplanation, optionalUnbounded(command.evidenceReferenceOrDescription()), initialStatus, Instant.now());
        return RevenueResponse.from(revenues.save(entity));
    }

    /** Confirmation transition exposed by the controlled workflow endpoint. */
    @Transactional
    public RevenueResponse confirm(Long revenueId, String evidenceReferenceOrDescription) {
        Revenue revenue = revenues.findById(revenueId).orElseThrow(() -> new RevenueNotFoundException(revenueId));
        if (revenue.getStatus() != RevenueStatus.PENDING_CONFIRMATION)
            throw new RevenueConflictException("Only Revenue awaiting confirmation can use this transition");
        revenue.confirm(requireEvidence(evidenceReferenceOrDescription)); return RevenueResponse.from(revenue);
    }

    /** Closed-period adjustment transition; endpoint authorization is currently deferred. */
    @Transactional
    public RevenueResponse confirmClosedPeriodAdjustment(Long revenueId, String evidenceReferenceOrDescription) {
        Revenue revenue = revenues.findById(revenueId).orElseThrow(() -> new RevenueNotFoundException(revenueId));
        boolean adjustment = revenue.getTransactionType() == RevenueTransactionType.Refund
                || revenue.getTransactionType() == RevenueTransactionType.Correction;
        if (!adjustment || revenue.getStatus() != RevenueStatus.PENDING_CLOSED_PERIOD_REVIEW)
            throw new RevenueConflictException("Only a closed-period Refund or Correction awaiting review can be confirmed here");
        revenue.confirm(requireEvidence(evidenceReferenceOrDescription)); return RevenueResponse.from(revenue);
    }

    private Exhibition requireExhibition(Long id) {
        return exhibitions.findById(id).filter(item -> SupportedExhibitions.containsCode(item.getCode()))
                .orElseThrow(() -> new com.messeflow.messeflowapi.exhibition.service.ExhibitionNotFoundException(id));
    }
    private static String trim(String s) { return s == null ? null : s.trim(); }
    private static String required(String value, String field, int min, int max) {
        String v = trim(value); if (v == null || v.length() < min) throw new RevenueValidationException(field, field + " is required");
        if (v.length() > max) throw new RevenueValidationException(field, field + " exceeds the maximum length of " + max);
        return v;
    }
    private static String optional(String value, String field, int max) {
        String v = trim(value); if (v != null && v.isEmpty()) return null;
        if (v != null && v.length() > max) throw new RevenueValidationException(field, field + " exceeds the maximum length of " + max);
        return v;
    }
    private static String optionalUnbounded(String value) { return value == null ? null : value.trim(); }
    private static String requireEvidence(String value) {
        String evidence = optionalUnbounded(value);
        if (evidence == null || evidence.isBlank()) throw new RevenueValidationException("evidenceReferenceOrDescription", "Supporting evidence reference or description is required to confirm");
        return evidence;
    }
    static String normalizeId(String id) { return id.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT); }
}
