package com.messeflow.messeflowapi.analytics;

import com.messeflow.messeflowapi.analytics.dto.DataCompleteness;
import com.messeflow.messeflowapi.analytics.service.FinancialAnalyticsService;
import com.messeflow.messeflowapi.expense.entity.ExpenseStatus;
import com.messeflow.messeflowapi.expense.service.*;
import com.messeflow.messeflowapi.exhibition.repository.ExhibitionRepository;
import com.messeflow.messeflowapi.financialplan.service.*;
import com.messeflow.messeflowapi.revenue.entity.RevenueStatus;
import com.messeflow.messeflowapi.revenue.service.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest @AutoConfigureMockMvc @Transactional
class FinancialAnalyticsIntegrationTest {
    private static final LocalDate START=LocalDate.parse("2027-01-01");
    private static final LocalDate END=LocalDate.parse("2027-12-31");
    @Autowired FinancialAnalyticsService analytics;
    @Autowired RevenueService revenue;
    @Autowired OperatingExpenseService expenses;
    @Autowired FinancialPlanService plans;
    @Autowired ExhibitionRepository exhibitions;
    @Autowired MockMvc mvc;

    @Test void calculatesApprovedPlanAchievementPlannedActualAndDeviationFormulas() throws Exception {
        String key=UUID.randomUUID().toString();
        recordRevenue("ITB-2027","R-"+key,"1000.00",START,END,RevenueStatus.CONFIRMED_ELIGIBLE);
        recordExpense("ITB-2027","E-"+key,"400.00",START,END,ExpenseStatus.CONFIRMED_ELIGIBLE);
        var plan=approvedPlan("ITB-2027","P-"+key,"1200.00","600.00",START,END);
        Long exhibitionId=id("ITB-2027");
        mvc.perform(get("/api/exhibitions/{id}/analytics",exhibitionId).queryParam("periodStart",START.toString()).queryParam("periodEnd",END.toString()).queryParam("selectedPlanId",plan.id().toString()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.financialDataSynthetic").value(true))
                .andExpect(jsonPath("$.revenue.value").value(1000.0)).andExpect(jsonPath("$.revenue.completeness").value("COMPLETE"))
                .andExpect(jsonPath("$.operatingExpenses.value").value(400.0)).andExpect(jsonPath("$.operatingProfit.value").value(600.0))
                .andExpect(jsonPath("$.financialPlanAchievement.status").value("PERCENTAGE"))
                .andExpect(jsonPath("$.financialPlanAchievement.percentage").value(100.0))
                .andExpect(jsonPath("$.plannedVsActualRevenue.variance").value(-200.0))
                .andExpect(jsonPath("$.plannedVsActualOperatingExpenses.variance").value(200.0))
                .andExpect(jsonPath("$.plannedVsActualOperatingProfit.variance").value(0.0));
    }

    @Test void pendingRecordsRemainVisibleButDoNotContributeAndBlockOperatingProfitAndAchievement() {
        String key=UUID.randomUUID().toString();
        recordRevenue("ITB-2027","PEND-R-"+key,"250.00",START,END,RevenueStatus.PENDING_CONFIRMATION);
        recordExpense("ITB-2027","CONF-E-"+key,"25.00",START,END,ExpenseStatus.CONFIRMED_ELIGIBLE);
        approvedPlan("ITB-2027","PEND-P-"+key,"300.00","100.00",START,END);
        var result=analytics.analyze(id("ITB-2027"),START,END,"FULL_EXHIBITION_PERIOD",null);
        assertNull(result.revenue().value());assertEquals(new BigDecimal("250.00"),result.revenue().pendingConfirmationValue());
        assertEquals(DataCompleteness.INCOMPLETE,result.revenue().completeness());
        assertEquals(new BigDecimal("25.00"),result.operatingExpenses().value());assertNull(result.operatingProfit().value());
        assertEquals(DataCompleteness.INCOMPLETE,result.operatingProfit().completeness());
        assertEquals("ACTUAL_INCOMPLETE",result.financialPlanAchievement().status());
    }

    @Test void missingInputsAreNotZeroAndReturnInsufficientDataAndNoPlanData() {
        var result=analytics.analyze(id("DEMO-B"),LocalDate.parse("1994-01-01"),LocalDate.parse("1994-01-31"),"MONTH",null);
        assertNull(result.revenue().value());assertEquals(DataCompleteness.INSUFFICIENT_DATA,result.revenue().completeness());
        assertNull(result.operatingExpenses().value());assertEquals(DataCompleteness.INSUFFICIENT_DATA,result.operatingExpenses().completeness());
        assertNull(result.operatingProfit().value());assertEquals(DataCompleteness.INSUFFICIENT_DATA,result.operatingProfit().completeness());
        assertEquals("NO_DATA",result.financialPlanAchievement().status());
    }

    @Test void exactPeriodMatchingAndAmbiguousApprovedPlansRequireSelection() {
        String key=UUID.randomUUID().toString();recordRevenue("ITB-2027","AMB-R-"+key,"100.00",START,END,RevenueStatus.CONFIRMED_ELIGIBLE);
        recordExpense("ITB-2027","AMB-E-"+key,"40.00",START,END,ExpenseStatus.CONFIRMED_ELIGIBLE);
        var first=approvedPlan("ITB-2027","AMB-P1-"+key,"100.00","40.00",START,END);
        approvedPlan("ITB-2027","AMB-P2-"+key,"120.00","60.00",START,END);
        var ambiguous=analytics.analyze(id("ITB-2027"),START,END,"FULL_EXHIBITION_PERIOD",null);
        assertEquals("AMBIGUOUS",ambiguous.financialPlanAchievement().status());assertNull(ambiguous.approvedPlan());assertEquals(2,ambiguous.financialPlanAchievement().candidatePlans().size());
        var selected=analytics.analyze(id("ITB-2027"),START,END,"FULL_EXHIBITION_PERIOD",first.id());
        assertEquals("PERCENTAGE",selected.financialPlanAchievement().status());assertEquals(first.id(),selected.approvedPlan().id());
        var mismatch=analytics.analyze(id("ITB-2027"),START,LocalDate.parse("2027-06-30"),"QUARTER",null);
        assertEquals("PERIOD_MISMATCH",mismatch.financialPlanAchievement().status());assertNull(mismatch.financialPlanAchievement().percentage());
    }

    @Test void zeroOrNegativePlannedProfitUsesAbsoluteVarianceWithoutPercentage() {
        String key=UUID.randomUUID().toString();recordRevenue("ITB-2027","ZERO-R-"+key,"100.00",START,END,RevenueStatus.CONFIRMED_ELIGIBLE);
        recordExpense("ITB-2027","ZERO-E-"+key,"100.00",START,END,ExpenseStatus.CONFIRMED_ELIGIBLE);
        approvedPlan("ITB-2027","ZERO-P-"+key,"100.00","100.00",START,END);
        var result=analytics.analyze(id("ITB-2027"),START,END,"FULL_EXHIBITION_PERIOD",null);
        assertEquals("ABSOLUTE_VARIANCE",result.financialPlanAchievement().status());
        assertNull(result.financialPlanAchievement().percentage());
        assertEquals(new BigDecimal("0.00"),result.financialPlanAchievement().absoluteVariance());
    }

    @Test void periodBoundariesAndExhibitionIsolationArePreserved() {
        String key=UUID.randomUUID().toString();LocalDate boundary=LocalDate.parse("2027-01-31");
        recordRevenue("ITB-2027","BOUND-R-"+key,"50.00",boundary,boundary,RevenueStatus.CONFIRMED_ELIGIBLE);
        recordExpense("ITB-2027","BOUND-E-"+key,"10.00",boundary,boundary,ExpenseStatus.CONFIRMED_ELIGIBLE);
        var included=analytics.analyze(id("ITB-2027"),LocalDate.parse("2027-01-01"),boundary,"MONTH",null);
        assertEquals(new BigDecimal("50.00"),included.revenue().value());assertEquals(new BigDecimal("40.00"),included.operatingProfit().value());
        assertEquals(31,included.periodDurationDays());
        var other=analytics.analyze(id("DEMO-A"),LocalDate.parse("2027-01-01"),boundary,"MONTH",null);
        assertEquals(DataCompleteness.INSUFFICIENT_DATA,other.revenue().completeness());assertNull(other.revenue().value());
        assertTrue(other.financialDataSynthetic());
    }

    @Test void comparisonSumsActualAcrossExhibitionsAndExplainsPlanExclusionsAndCoverage() throws Exception {
        String key=UUID.randomUUID().toString();
        recordRevenue("ITB-2027","CMP-IR-"+key,"100.00",START,END,RevenueStatus.CONFIRMED_ELIGIBLE);
        recordExpense("ITB-2027","CMP-IE-"+key,"40.00",START,END,ExpenseStatus.CONFIRMED_ELIGIBLE);
        approvedPlan("ITB-2027","CMP-IP-"+key,"100.00","40.00",START,END);
        recordRevenue("DEMO-A","CMP-DR-"+key,"200.00",START,END,RevenueStatus.CONFIRMED_ELIGIBLE);
        recordExpense("DEMO-A","CMP-DE-"+key,"50.00",START,END,ExpenseStatus.CONFIRMED_ELIGIBLE);
        String body="{\"exhibitions\":[{\"exhibitionId\":"+id("ITB-2027")+",\"periodStart\":\""+START+"\",\"periodEnd\":\""+END+"\",\"periodType\":\"FULL_EXHIBITION_PERIOD\"},{\"exhibitionId\":"+id("DEMO-A")+",\"periodStart\":\""+START+"\",\"periodEnd\":\""+END+"\",\"periodType\":\"FULL_EXHIBITION_PERIOD\"}]}";
        mvc.perform(post("/api/analytics/exhibitions/comparison").contentType("application/json").content(body))
                .andExpect(status().isOk()).andExpect(jsonPath("$.combinedActualOperatingProfit.value").value(210.0))
                .andExpect(jsonPath("$.combinedActualOperatingProfit.status").value("CALCULATED"))
                .andExpect(jsonPath("$.combinedFinancialPlanAchievement.value").value(100.0))
                .andExpect(jsonPath("$.combinedAbsoluteVariance.value").value(0.0))
                .andExpect(jsonPath("$.allFinancialDataSynthetic").value(true));
    }

    @Test void comparisonWarnsWhenPeriodsOrFinancialCoverageDifferWithoutHidingExhibitions() {
        String key=UUID.randomUUID().toString();
        recordRevenue("ITB-2027","WARN-R-"+key,"100.00",START,END,RevenueStatus.CONFIRMED_ELIGIBLE);
        recordExpense("ITB-2027","WARN-E-"+key,"10.00",START,END,ExpenseStatus.CONFIRMED_ELIGIBLE);
        var request=new com.messeflow.messeflowapi.analytics.dto.ExhibitionComparisonRequest(java.util.List.of(
                new com.messeflow.messeflowapi.analytics.dto.ExhibitionPeriodRequest(id("ITB-2027"),START,END,"FULL_EXHIBITION_PERIOD"),
                new com.messeflow.messeflowapi.analytics.dto.ExhibitionPeriodRequest(id("DEMO-A"),LocalDate.parse("2027-01-01"),LocalDate.parse("2027-03-31"),"QUARTER")),null);
        var result=analytics.compare(request);
        assertEquals(2,result.exhibitions().size());assertFalse(result.financiallyComparable());
        assertTrue(result.warnings().stream().anyMatch(w->w.contains("different period types")));
    }

    private void recordRevenue(String code,String tx,String amount,LocalDate start,LocalDate end,RevenueStatus status){
        revenue.recordImported(new RevenueImportCommand(code,tx,"Standard","Analytics test","Sponsorship",new BigDecimal(amount),start,end,null,null,null,null,null,null,null),status);
    }
    private void recordExpense(String code,String tx,String amount,LocalDate start,LocalDate end,ExpenseStatus status){
        expenses.recordImported(new ExpenseImportCommand(code,tx,"Standard","Analytics test","Venue & Facilities",new BigDecimal(amount),start,end,null,null,null,null,null,null,null),status);
    }
    private com.messeflow.messeflowapi.financialplan.dto.FinancialPlanResponse approvedPlan(String code,String planId,String revenue,String opex,LocalDate start,LocalDate end){
        var saved=plans.recordImportedDraft(new FinancialPlanImportCommand(code,planId,new BigDecimal(revenue),new BigDecimal(opex),start,end));return plans.approve(saved.id());
    }
    private Long id(String code){return exhibitions.findByCode(code).orElseThrow().getId();}
}
