package com.messeflow.messeflowapi.financialplan.entity;

import com.messeflow.messeflowapi.exhibition.entity.Exhibition;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name="financial_plans",uniqueConstraints=@UniqueConstraint(name="uk_financial_plan_exhibition_plan_id",columnNames={"exhibition_id","plan_id"}))
public class FinancialPlan {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch=FetchType.LAZY,optional=false)
    @JoinColumn(name="exhibition_id",nullable=false,updatable=false,foreignKey=@ForeignKey(name="fk_financial_plan_exhibition"))
    private Exhibition exhibition;
    @Column(name="plan_id",nullable=false,length=50,updatable=false) private String planId;
    @Column(name="planned_revenue",nullable=false,columnDefinition="numeric",updatable=false) private BigDecimal plannedRevenue;
    @Column(name="planned_operating_expenses",nullable=false,columnDefinition="numeric",updatable=false) private BigDecimal plannedOperatingExpenses;
    @Column(name="planned_operating_profit",nullable=false,columnDefinition="numeric",updatable=false) private BigDecimal plannedOperatingProfit;
    @Column(name="plan_period_start",nullable=false,updatable=false) private LocalDate planPeriodStart;
    @Column(name="plan_period_end",nullable=false,updatable=false) private LocalDate planPeriodEnd;
    @Enumerated(EnumType.STRING) @Column(nullable=false,length=16) private FinancialPlanStatus status;
    @Column(name="financial_data_synthetic",nullable=false,updatable=false) private boolean financialDataSynthetic;
    @Column(name="created_at",nullable=false,updatable=false) private Instant createdAt;
    @Column(name="approved_at") private Instant approvedAt;

    protected FinancialPlan(){ }
    public FinancialPlan(Exhibition exhibition,String planId,BigDecimal plannedRevenue,BigDecimal plannedOperatingExpenses,
                         LocalDate planPeriodStart,LocalDate planPeriodEnd,Instant now){
        this.exhibition=exhibition;this.planId=planId;this.plannedRevenue=plannedRevenue;this.plannedOperatingExpenses=plannedOperatingExpenses;
        this.plannedOperatingProfit=plannedRevenue.subtract(plannedOperatingExpenses);this.planPeriodStart=planPeriodStart;
        this.planPeriodEnd=planPeriodEnd;this.status=FinancialPlanStatus.DRAFT;
        this.financialDataSynthetic=Boolean.TRUE.equals(exhibition.getFinancialDataSynthetic());this.createdAt=now;
    }
    public void approve(){if(status!=FinancialPlanStatus.DRAFT)throw new IllegalStateException("Only a Draft Financial Plan can be approved");status=FinancialPlanStatus.APPROVED;approvedAt=Instant.now();}
    public Long getId(){return id;} public Exhibition getExhibition(){return exhibition;} public String getPlanId(){return planId;}
    public BigDecimal getPlannedRevenue(){return plannedRevenue;} public BigDecimal getPlannedOperatingExpenses(){return plannedOperatingExpenses;}
    public BigDecimal getPlannedOperatingProfit(){return plannedOperatingProfit;} public LocalDate getPlanPeriodStart(){return planPeriodStart;}
    public LocalDate getPlanPeriodEnd(){return planPeriodEnd;} public FinancialPlanStatus getStatus(){return status;}
    public boolean isFinancialDataSynthetic(){return financialDataSynthetic;} public Instant getCreatedAt(){return createdAt;} public Instant getApprovedAt(){return approvedAt;}
}
