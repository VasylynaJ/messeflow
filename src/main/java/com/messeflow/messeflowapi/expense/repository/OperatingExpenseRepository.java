package com.messeflow.messeflowapi.expense.repository;

import com.messeflow.messeflowapi.expense.entity.OperatingExpense;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface OperatingExpenseRepository extends JpaRepository<OperatingExpense,Long> {
    List<OperatingExpense> findAllByExhibition_IdOrderById(Long exhibitionId);
    Optional<OperatingExpense> findByExhibition_IdAndTransactionIdKey(Long exhibitionId,String transactionIdKey);
}
