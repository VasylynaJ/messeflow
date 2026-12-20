package com.messeflow.messeflowapi.financialplan.dto;

import java.time.LocalDate;
import java.util.List;

/** Analysis-time resolution only; the selected plan is not persisted or changed. */
public record FinancialPlanResolution(Long exhibitionId,LocalDate periodStart,LocalDate periodEnd,
        String resolution,List<FinancialPlanResponse> matchingApprovedPlans,
        List<FinancialPlanResponse> periodMismatchedApprovedPlans,FinancialPlanResponse selectedPlan,
        boolean financialPlanAchievementBlocked,String reason){ }
