package com.messeflow.messeflowapi.analytics.dto;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
public record ExhibitionPeriodRequest(@NotNull Long exhibitionId, @NotNull LocalDate periodStart,
        @NotNull LocalDate periodEnd, @NotNull String periodType) { }
