package com.messeflow.messeflowapi.exhibition.service;

import com.messeflow.messeflowapi.exhibition.catalogue.SupportedExhibitions;
import com.messeflow.messeflowapi.exhibition.dto.ExhibitionResponse;
import com.messeflow.messeflowapi.exhibition.entity.Exhibition;
import com.messeflow.messeflowapi.exhibition.repository.ExhibitionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.Comparator;

@Service
@Transactional(readOnly = true)
public class ExhibitionService {
    private final ExhibitionRepository repository;

    public ExhibitionService(ExhibitionRepository repository) { this.repository = repository; }

    public List<ExhibitionResponse> findAll() {
        List<String> codes = SupportedExhibitions.ALL.stream().map(SupportedExhibitions.Entry::code).toList();
        return repository.findAllByCodeIn(codes).stream()
                .filter(exhibition -> SupportedExhibitions.containsCode(exhibition.getCode()))
                .sorted(Comparator.comparingInt(exhibition -> codes.indexOf(exhibition.getCode())))
                .map(ExhibitionResponse::from).toList();
    }

    public ExhibitionResponse findById(Long id) {
        Exhibition exhibition = repository.findById(id)
                .filter(item -> SupportedExhibitions.containsCode(item.getCode()))
                .orElseThrow(() -> new ExhibitionNotFoundException(id));
        return ExhibitionResponse.from(exhibition);
    }

}
