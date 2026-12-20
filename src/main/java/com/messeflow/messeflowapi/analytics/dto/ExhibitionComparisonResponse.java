package com.messeflow.messeflowapi.analytics.dto;
import java.util.List;
public record ExhibitionComparisonResponse(List<FinancialAnalyticsResponse> exhibitions,
        CombinedMetric combinedActualOperatingProfit, CombinedMetric combinedFinancialPlanAchievement,
        CombinedMetric combinedAbsoluteVariance, boolean financiallyComparable,
        List<String> warnings, boolean allFinancialDataSynthetic) { }
