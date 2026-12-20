package com.messeflow.messeflowapi.exhibition.repository;

import com.messeflow.messeflowapi.exhibition.entity.Exhibition;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ExhibitionRepository extends JpaRepository<Exhibition, Long> {
    Optional<Exhibition> findByCode(String code);
    List<Exhibition> findAllByCodeIn(List<String> codes);
}
