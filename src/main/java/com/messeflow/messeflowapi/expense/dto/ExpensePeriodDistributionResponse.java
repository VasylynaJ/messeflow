package com.messeflow.messeflowapi.expense.dto;

import com.messeflow.messeflowapi.expense.entity.ExpensePeriodDistribution;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record ExpensePeriodDistributionResponse(Long id,Long expenseId,int revision,String calculationBasis,String status,
        Instant createdAt,Instant confirmedAt,List<Portion> portions){
    public record Portion(LocalDate periodStart,LocalDate periodEnd,BigDecimal actualUseValue,BigDecimal allocatedAmount){}
    public static ExpensePeriodDistributionResponse from(ExpensePeriodDistribution d){return new ExpensePeriodDistributionResponse(d.getId(),d.getExpense().getId(),d.getRevisionNumber(),d.getCalculationBasis(),d.getStatus().name(),d.getCreatedAt(),d.getConfirmedAt(),d.getPortions().stream().map(p->new Portion(p.getPeriodStart(),p.getPeriodEnd(),p.getActualUseValue(),p.getAllocatedAmount())).toList());}
}
