package com.messeflow.messeflowapi.analytics.dto;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
public record CombinedMetric(BigDecimal value, boolean complete, String status,
        List<Long> includedExhibitionIds, List<ComparisonExclusion> excludedExhibitions,
        Map<Long,DataCompleteness> completenessByExhibition, String message) { }
