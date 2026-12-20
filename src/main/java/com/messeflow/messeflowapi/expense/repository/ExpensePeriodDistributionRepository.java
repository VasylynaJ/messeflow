package com.messeflow.messeflowapi.expense.repository;

import com.messeflow.messeflowapi.expense.entity.ExpensePeriodDistribution;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ExpensePeriodDistributionRepository extends JpaRepository<ExpensePeriodDistribution,Long> {
    Optional<ExpensePeriodDistribution> findTopByExpense_IdOrderByRevisionNumberDesc(Long expenseId);
    List<ExpensePeriodDistribution> findAllByExpense_IdOrderByRevisionNumber(Long expenseId);
}
