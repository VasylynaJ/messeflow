package com.messeflow.messeflowapi.analytics.controller;

import com.messeflow.messeflowapi.analytics.dto.*;
import com.messeflow.messeflowapi.analytics.service.AnalyticsValidationException;
import com.messeflow.messeflowapi.analytics.service.FinancialAnalyticsService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;
import java.time.ZoneId;

@RestController
public class FinancialAnalyticsController {
    private static final ZoneId REPORTING_ZONE=ZoneId.of("Europe/Berlin");
    private final FinancialAnalyticsService analytics;
    public FinancialAnalyticsController(FinancialAnalyticsService analytics){this.analytics=analytics;}

    @GetMapping("/api/exhibitions/{exhibitionId}/analytics")
    public FinancialAnalyticsResponse analyze(@PathVariable Long exhibitionId,
            @RequestParam(required=false) LocalDate periodStart,
            @RequestParam(required=false) LocalDate periodEnd,
            @RequestParam(required=false) String periodType,
            @RequestParam(required=false) Long selectedPlanId){
        if((periodStart==null)!=(periodEnd==null))throw new AnalyticsValidationException("period","periodStart and periodEnd must be supplied together");
        if(periodStart==null){if(periodType!=null&&!periodType.equals("MONTH"))throw new AnalyticsValidationException("period","periodStart and periodEnd are required for non-month periods");LocalDate firstOfCurrentMonth=LocalDate.now(REPORTING_ZONE).withDayOfMonth(1);periodStart=firstOfCurrentMonth.minusMonths(1);periodEnd=firstOfCurrentMonth.minusDays(1);if(periodType==null)periodType="MONTH";}
        return analytics.analyze(exhibitionId,periodStart,periodEnd,periodType,selectedPlanId);
    }

    @PostMapping("/api/analytics/exhibitions/comparison")
    public ExhibitionComparisonResponse compare(@Valid @RequestBody ExhibitionComparisonRequest request){return analytics.compare(request);}
}
