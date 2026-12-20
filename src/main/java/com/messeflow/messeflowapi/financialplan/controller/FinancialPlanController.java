package com.messeflow.messeflowapi.financialplan.controller;

import com.messeflow.messeflowapi.financialplan.dto.FinancialPlanResolution;
import com.messeflow.messeflowapi.financialplan.dto.FinancialPlanResponse;
import com.messeflow.messeflowapi.financialplan.service.FinancialPlanService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;
import java.util.List;

@RestController
public class FinancialPlanController {
    private final FinancialPlanService service;
    public FinancialPlanController(FinancialPlanService service){this.service=service;}
    @GetMapping("/api/exhibitions/{exhibitionId}/financial-plans")
    public List<FinancialPlanResponse> findByExhibition(@PathVariable Long exhibitionId){return service.findByExhibition(exhibitionId);}
    @GetMapping("/api/financial-plans/{planDatabaseId}")
    public FinancialPlanResponse findById(@PathVariable Long planDatabaseId){return service.findById(planDatabaseId);}
    @GetMapping("/api/exhibitions/{exhibitionId}/financial-plans/resolution")
    public FinancialPlanResolution resolve(@PathVariable Long exhibitionId,
            @RequestParam @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate periodStart,
            @RequestParam @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate periodEnd,
            @RequestParam(required=false) Long selectedPlanId){
        return service.resolve(exhibitionId,periodStart,periodEnd,selectedPlanId);
    }
    @PostMapping("/api/financial-plans/{planDatabaseId}/approve")
    public FinancialPlanResponse approve(@PathVariable Long planDatabaseId){return service.approve(planDatabaseId);}
}
