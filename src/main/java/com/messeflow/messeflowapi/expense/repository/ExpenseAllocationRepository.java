package com.messeflow.messeflowapi.expense.repository;

import com.messeflow.messeflowapi.expense.entity.ExpenseAllocation;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ExpenseAllocationRepository extends JpaRepository<ExpenseAllocation,Long> {
    Optional<ExpenseAllocation> findTopByOperatingExpense_IdOrderByRevisionNumberDesc(Long expenseId);
    List<ExpenseAllocation> findAllByOperatingExpense_IdOrderByRevisionNumber(Long expenseId);
    List<ExpenseAllocation> findAllByPortions_Exhibition_Id(Long exhibitionId);
}
