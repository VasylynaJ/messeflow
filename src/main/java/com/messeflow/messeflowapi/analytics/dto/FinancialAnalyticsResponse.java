package com.messeflow.messeflowapi.analytics.dto;
import com.messeflow.messeflowapi.financialplan.dto.FinancialPlanResponse;
import java.time.LocalDate;
public record FinancialAnalyticsResponse(Long exhibitionId, String exhibitionCode, String exhibitionName,
        boolean financialDataSynthetic, LocalDate periodStart, LocalDate periodEnd, long periodDurationDays, String periodType,
        KpiMetric revenue, KpiMetric operatingExpenses, KpiMetric operatingProfit,
        FinancialPlanResponse approvedPlan, FinancialPlanAchievement financialPlanAchievement,
        PlanActualMeasure plannedVsActualRevenue, PlanActualMeasure plannedVsActualOperatingExpenses,
        PlanActualMeasure plannedVsActualOperatingProfit, DeviationAnalysis deviationAnalysis,
        boolean financiallyComparable, java.util.List<String> warnings) { }
