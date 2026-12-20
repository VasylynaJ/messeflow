package com.messeflow.messeflowapi.imports.repository;
import com.messeflow.messeflowapi.imports.entity.ImportBatch;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.util.Optional;
public interface ImportBatchRepository extends JpaRepository<ImportBatch,Long> {
 @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select b from ImportBatch b where b.id=:id") Optional<ImportBatch> findLockedById(@Param("id") Long id);
}
