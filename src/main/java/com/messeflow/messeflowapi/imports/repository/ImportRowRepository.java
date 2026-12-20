package com.messeflow.messeflowapi.imports.repository;
import com.messeflow.messeflowapi.imports.entity.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface ImportRowRepository extends JpaRepository<ImportRow,Long> {
 List<ImportRow> findAllByBatch_IdOrderBySourceRowNumber(Long batchId);
 List<ImportRow> findAllByBatch_IdAndStatusOrderBySourceRowNumber(Long batchId,ImportRowStatus status);
}
