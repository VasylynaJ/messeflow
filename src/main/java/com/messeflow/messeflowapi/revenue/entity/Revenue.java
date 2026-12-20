package com.messeflow.messeflowapi.revenue.entity;

import com.messeflow.messeflowapi.exhibition.entity.Exhibition;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "revenues", uniqueConstraints = @UniqueConstraint(name = "uk_revenue_exhibition_transaction", columnNames = {"exhibition_id", "transaction_id_key"}))
public class Revenue {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "exhibition_id", nullable = false, updatable = false, foreignKey = @ForeignKey(name = "fk_revenue_exhibition"))
    private Exhibition exhibition;

    @Column(name = "transaction_id", nullable = false, updatable = false, columnDefinition = "text")
    private String transactionId;
    @Column(name = "transaction_id_key", nullable = false, updatable = false, columnDefinition = "text")
    private String transactionIdKey;
    @Enumerated(EnumType.STRING) @Column(name = "transaction_type", nullable = false, length = 20)
    private RevenueTransactionType transactionType;
    @Column(nullable = false, length = 500) private String description;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 40) private RevenueCategory category;
    @Column(nullable = false, columnDefinition = "numeric") private BigDecimal amount;
    @Column(name = "service_start_date", nullable = false) private LocalDate serviceStartDate;
    @Column(name = "service_end_date", nullable = false) private LocalDate serviceEndDate;
    @Column(length = 150) private String customer;
    @Column(length = 150) private String partner;
    @Column(length = 150) private String supplier;
    @Column(name = "original_transaction_id", columnDefinition = "text") private String originalTransactionId;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "original_revenue_id") private Revenue originalRevenue;
    @Column(name = "correction_reason", columnDefinition = "text") private String correctionReason;
    @Column(name = "other_explanation", length = 250) private String otherExplanation;
    @Column(name = "evidence_reference_or_description", columnDefinition = "text") private String evidenceReferenceOrDescription;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 40) private RevenueStatus status;
    @Column(name = "financial_data_synthetic", nullable = false, updatable = false) private boolean financialDataSynthetic;
    @Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;
    @Column(name = "confirmed_at") private Instant confirmedAt;

    protected Revenue() { }

    public Revenue(Exhibition exhibition, String transactionId, String transactionIdKey,
                   RevenueTransactionType transactionType, String description, RevenueCategory category,
                   BigDecimal amount, LocalDate serviceStartDate, LocalDate serviceEndDate,
                   String customer, String partner, String supplier, String originalTransactionId,
                   Revenue originalRevenue, String correctionReason, String otherExplanation,
                   String evidenceReferenceOrDescription,
                   RevenueStatus status, Instant now) {
        this.exhibition = exhibition; this.transactionId = transactionId; this.transactionIdKey = transactionIdKey;
        this.transactionType = transactionType; this.description = description; this.category = category;
        this.amount = amount; this.serviceStartDate = serviceStartDate; this.serviceEndDate = serviceEndDate;
        this.customer = customer; this.partner = partner; this.supplier = supplier;
        this.originalTransactionId = originalTransactionId; this.originalRevenue = originalRevenue;
        this.correctionReason = correctionReason; this.otherExplanation = otherExplanation;
        this.evidenceReferenceOrDescription = evidenceReferenceOrDescription; this.status = status;
        this.financialDataSynthetic = Boolean.TRUE.equals(exhibition.getFinancialDataSynthetic());
        this.createdAt = now;
        if (status == RevenueStatus.CONFIRMED_ELIGIBLE) this.confirmedAt = now;
    }

    public Long getId() { return id; }
    public Exhibition getExhibition() { return exhibition; }
    public String getTransactionId() { return transactionId; }
    public String getTransactionIdKey() { return transactionIdKey; }
    public RevenueTransactionType getTransactionType() { return transactionType; }
    public String getDescription() { return description; }
    public RevenueCategory getCategory() { return category; }
    public BigDecimal getAmount() { return amount; }
    public LocalDate getServiceStartDate() { return serviceStartDate; }
    public LocalDate getServiceEndDate() { return serviceEndDate; }
    public String getCustomer() { return customer; }
    public String getPartner() { return partner; }
    public String getSupplier() { return supplier; }
    public String getOriginalTransactionId() { return originalTransactionId; }
    public Revenue getOriginalRevenue() { return originalRevenue; }
    public String getCorrectionReason() { return correctionReason; }
    public String getOtherExplanation() { return otherExplanation; }
    public String getEvidenceReferenceOrDescription() { return evidenceReferenceOrDescription; }
    public RevenueStatus getStatus() { return status; }
    public boolean isFinancialDataSynthetic() { return financialDataSynthetic; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getConfirmedAt() { return confirmedAt; }

    public void confirm(String evidence) {
        this.evidenceReferenceOrDescription = evidence;
        this.status = RevenueStatus.CONFIRMED_ELIGIBLE;
        this.confirmedAt = Instant.now();
    }
}
