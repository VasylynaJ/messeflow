package com.messeflow.messeflowapi.financialplan.repository;

import com.messeflow.messeflowapi.financialplan.entity.FinancialPlan;
import com.messeflow.messeflowapi.financialplan.entity.FinancialPlanStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface FinancialPlanRepository extends JpaRepository<FinancialPlan,Long>{
    List<FinancialPlan> findAllByExhibition_IdOrderById(Long exhibitionId);
    List<FinancialPlan> findAllByExhibition_IdAndStatusOrderById(Long exhibitionId,FinancialPlanStatus status);
    List<FinancialPlan> findAllByExhibition_IdAndStatusAndPlanPeriodStartAndPlanPeriodEndOrderById(Long exhibitionId,FinancialPlanStatus status,LocalDate start,LocalDate end);
    Optional<FinancialPlan> findByExhibition_IdAndPlanId(Long exhibitionId,String planId);
}
