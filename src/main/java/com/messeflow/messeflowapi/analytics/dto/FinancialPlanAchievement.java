package com.messeflow.messeflowapi.analytics.dto;
import com.messeflow.messeflowapi.financialplan.dto.FinancialPlanResponse;
import java.math.BigDecimal;
import java.util.List;
public record FinancialPlanAchievement(String status, BigDecimal percentage, BigDecimal absoluteVariance,
        BigDecimal actualOperatingProfit, BigDecimal plannedOperatingProfit,
        List<FinancialPlanResponse> candidatePlans, List<FinancialPlanResponse> periodMismatchedPlans,
        Long selectedPlanId, String message) { }
