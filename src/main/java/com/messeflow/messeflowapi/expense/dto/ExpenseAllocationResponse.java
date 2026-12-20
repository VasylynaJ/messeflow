package com.messeflow.messeflowapi.expense.dto;

import com.messeflow.messeflowapi.expense.entity.ExpenseAllocation;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record ExpenseAllocationResponse(Long id, Long expenseId, int revision, String driver, String status,
        Instant createdAt, Instant confirmedAt, List<Portion> portions) {
    public record Portion(Long exhibitionId, String exhibitionCode, BigDecimal driverValue, BigDecimal allocatedAmount) { }
    public static ExpenseAllocationResponse from(ExpenseAllocation allocation) {
        return new ExpenseAllocationResponse(allocation.getId(), allocation.getOperatingExpense().getId(),
                allocation.getRevisionNumber(), allocation.getDriver().name(), allocation.getStatus().name(),
                allocation.getCreatedAt(), allocation.getConfirmedAt(), allocation.getPortions().stream().map(p ->
                new Portion(p.getExhibition().getId(), p.getExhibition().getCode(), p.getDriverValue(), p.getAllocatedAmount())).toList());
    }
    public static ExpenseAllocationResponse forExhibition(ExpenseAllocation allocation, Long exhibitionId) {
        ExpenseAllocationResponse full=from(allocation);
        return new ExpenseAllocationResponse(full.id(),full.expenseId(),full.revision(),full.driver(),full.status(),
                full.createdAt(),full.confirmedAt(),full.portions().stream().filter(p->p.exhibitionId().equals(exhibitionId)).toList());
    }
}
