package com.messeflow.messeflowapi.revenue.controller;

import com.messeflow.messeflowapi.revenue.dto.RevenuePeriodSummary;
import com.messeflow.messeflowapi.revenue.dto.RevenueResponse;
import com.messeflow.messeflowapi.revenue.service.RevenueService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.List;

@RestController
public class RevenueController {
    public record ConfirmationRequest(@NotBlank @Size(max = 2000) String evidenceReferenceOrDescription) { }
    private final RevenueService service;
    public RevenueController(RevenueService service) { this.service = service; }

    @GetMapping("/api/exhibitions/{exhibitionId}/revenue")
    public List<RevenueResponse> findByExhibition(@PathVariable Long exhibitionId) { return service.findByExhibition(exhibitionId); }

    @GetMapping("/api/revenue/{revenueId}")
    public RevenueResponse findById(@PathVariable Long revenueId) { return service.findById(revenueId); }

    @GetMapping("/api/exhibitions/{exhibitionId}/revenue/summary")
    public RevenuePeriodSummary summarize(@PathVariable Long exhibitionId,
          @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate periodStart,
          @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate periodEnd) {
        return service.summarize(exhibitionId, periodStart, periodEnd);
    }

    @PostMapping("/api/revenue/{revenueId}/confirm")
    public RevenueResponse confirm(@PathVariable Long revenueId, @Valid @RequestBody ConfirmationRequest request) {
        return service.confirm(revenueId, request.evidenceReferenceOrDescription());
    }

    @PostMapping("/api/revenue/{revenueId}/confirm-closed-period-adjustment")
    public RevenueResponse confirmClosedPeriodAdjustment(@PathVariable Long revenueId, @Valid @RequestBody ConfirmationRequest request) {
        return service.confirmClosedPeriodAdjustment(revenueId, request.evidenceReferenceOrDescription());
    }
}
