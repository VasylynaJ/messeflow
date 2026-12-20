package com.messeflow.messeflowapi.financialplan.dto;

import com.messeflow.messeflowapi.financialplan.entity.FinancialPlan;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record FinancialPlanResponse(Long id,Long exhibitionId,String exhibitionCode,String planId,
        BigDecimal plannedRevenue,BigDecimal plannedOperatingExpenses,BigDecimal plannedOperatingProfit,
        LocalDate planPeriodStart,LocalDate planPeriodEnd,String status,boolean financialDataSynthetic,
        Instant createdAt,Instant approvedAt){
    public static FinancialPlanResponse from(FinancialPlan p){return new FinancialPlanResponse(p.getId(),p.getExhibition().getId(),p.getExhibition().getCode(),p.getPlanId(),p.getPlannedRevenue(),p.getPlannedOperatingExpenses(),p.getPlannedOperatingProfit(),p.getPlanPeriodStart(),p.getPlanPeriodEnd(),p.getStatus().label(),p.isFinancialDataSynthetic(),p.getCreatedAt(),p.getApprovedAt());}
}
