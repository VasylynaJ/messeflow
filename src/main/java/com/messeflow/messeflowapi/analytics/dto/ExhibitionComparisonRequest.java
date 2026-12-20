package com.messeflow.messeflowapi.analytics.dto;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;
import java.util.Map;
public record ExhibitionComparisonRequest(@NotEmpty List<@Valid ExhibitionPeriodRequest> exhibitions,
        Map<Long,Long> selectedPlanIds) { }
