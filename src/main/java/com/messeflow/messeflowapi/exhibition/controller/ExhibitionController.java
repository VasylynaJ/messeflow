package com.messeflow.messeflowapi.exhibition.controller;

import com.messeflow.messeflowapi.exhibition.dto.ExhibitionResponse;
import com.messeflow.messeflowapi.exhibition.service.ExhibitionService;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
// Authentication and role authorization remain deferred for this MVP catalogue API.
@RequestMapping("/api/exhibitions")
public class ExhibitionController {
    private final ExhibitionService service;

    public ExhibitionController(ExhibitionService service) { this.service = service; }

    @GetMapping
    public List<ExhibitionResponse> findAll() { return service.findAll(); }

    @GetMapping("/{id}")
    public ExhibitionResponse findById(@PathVariable Long id) { return service.findById(id); }

}
