package com.messeflow.messeflowapi.revenue.repository;

import com.messeflow.messeflowapi.revenue.entity.Revenue;
import com.messeflow.messeflowapi.revenue.entity.RevenueStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface RevenueRepository extends JpaRepository<Revenue, Long> {
    List<Revenue> findAllByExhibition_IdOrderById(Long exhibitionId);
    Optional<Revenue> findByIdAndExhibition_Id(Long id, Long exhibitionId);
    Optional<Revenue> findByExhibition_IdAndTransactionIdKey(Long exhibitionId, String transactionIdKey);
    List<Revenue> findAllByExhibition_IdAndStatusAndServiceStartDateGreaterThanEqualAndServiceEndDateLessThanEqual(
            Long exhibitionId, RevenueStatus status, LocalDate start, LocalDate end);
    List<Revenue> findAllByExhibition_IdAndStatusAndServiceStartDateLessThanEqualAndServiceEndDateGreaterThanEqual(
            Long exhibitionId, RevenueStatus status, LocalDate end, LocalDate start);
    List<Revenue> findAllByExhibition_IdAndStatusNotAndServiceStartDateLessThanEqualAndServiceEndDateGreaterThanEqual(
            Long exhibitionId, RevenueStatus status, LocalDate end, LocalDate start);
}
