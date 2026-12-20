package com.messeflow.messeflowapi.analytics.dto;
public record DeviationAnalysis(PlanActualMeasure revenue, PlanActualMeasure operatingExpenses,
                                PlanActualMeasure operatingProfit) { }
