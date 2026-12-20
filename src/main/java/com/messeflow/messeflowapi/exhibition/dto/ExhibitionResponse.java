package com.messeflow.messeflowapi.exhibition.dto;

import com.messeflow.messeflowapi.exhibition.entity.Exhibition;

public record ExhibitionResponse(Long id, String name, String code, boolean demoExhibition,
                                 boolean financialDataSynthetic) {
    public static ExhibitionResponse from(Exhibition exhibition) {
        return new ExhibitionResponse(exhibition.getId(), exhibition.getName(), exhibition.getCode(),
                Boolean.TRUE.equals(exhibition.getDemoExhibition()),
                Boolean.TRUE.equals(exhibition.getFinancialDataSynthetic()));
    }
}
