package com.messeflow.messeflowapi.financialplan.service;

import com.messeflow.messeflowapi.exhibition.entity.Exhibition;
import com.messeflow.messeflowapi.exhibition.repository.ExhibitionRepository;
import com.messeflow.messeflowapi.financialplan.controller.FinancialPlanController;
import com.messeflow.messeflowapi.financialplan.entity.*;
import com.messeflow.messeflowapi.financialplan.repository.FinancialPlanRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.bind.annotation.*;
import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class FinancialPlanServiceTest {
    FinancialPlanRepository plans; ExhibitionRepository exhibitions; FinancialPlanService service; Exhibition itb,demo;
    @BeforeEach void setup(){
        plans=mock(FinancialPlanRepository.class);exhibitions=mock(ExhibitionRepository.class);service=new FinancialPlanService(plans,exhibitions);
        itb=exhibition(1L,"ITB-2027",true);demo=exhibition(2L,"DEMO-A",true);
        when(exhibitions.findByCode("ITB-2027")).thenReturn(Optional.of(itb));
        when(exhibitions.findById(1L)).thenReturn(Optional.of(itb));when(exhibitions.findById(2L)).thenReturn(Optional.of(demo));
        when(plans.save(any())).thenAnswer(i->i.getArgument(0));
    }
    @Test void createsValidDraftPlan(){var response=service.recordImportedDraft(command("P-1","120.00","50.00",LocalDate.of(2027,1,1),LocalDate.of(2027,12,31)));assertEquals("Draft",response.status());assertEquals(new BigDecimal("70.00"),response.plannedOperatingProfit());}
    @Test void calculatesPlannedOperatingProfit(){var response=service.recordImportedDraft(command("P-2","0","0",LocalDate.of(2027,1,1),LocalDate.of(2027,1,1)));assertEquals(new BigDecimal("0.00"),response.plannedOperatingProfit());}
    @Test void rejectsMissingPlannedRevenue(){var c=command("P-3","1","1",LocalDate.now(),LocalDate.now());var bad=new FinancialPlanImportCommand(c.exhibitionCode(),c.planId(),null,c.plannedOperatingExpenses(),c.planPeriodStart(),c.planPeriodEnd());assertThrows(FinancialPlanValidationException.class,()->service.recordImportedDraft(bad));}
    @Test void rejectsMissingPlannedExpenses(){var c=command("P-4","1","1",LocalDate.now(),LocalDate.now());var bad=new FinancialPlanImportCommand(c.exhibitionCode(),c.planId(),c.plannedRevenue(),null,c.planPeriodStart(),c.planPeriodEnd());assertThrows(FinancialPlanValidationException.class,()->service.recordImportedDraft(bad));}
    @Test void rejectsMoreThanTwoDecimalPlaces(){assertThrows(FinancialPlanValidationException.class,()->service.recordImportedDraft(command("P-5","1.001","1",LocalDate.now(),LocalDate.now())));}
    @Test void rejectsNegativeAmounts(){assertThrows(FinancialPlanValidationException.class,()->service.recordImportedDraft(command("P-6","-1","1",LocalDate.now(),LocalDate.now())));}
    @Test void rejectsReversedDateRange(){assertThrows(FinancialPlanValidationException.class,()->service.recordImportedDraft(command("P-7","1","1",LocalDate.of(2027,2,2),LocalDate.of(2027,2,1))));}
    @Test void allowsEqualDateBoundaries(){assertEquals(LocalDate.of(2027,4,1),service.recordImportedDraft(command("P-8","1","1",LocalDate.of(2027,4,1),LocalDate.of(2027,4,1))).planPeriodEnd());}
    @Test void rejectsDuplicatePlanIdWithinExhibition(){when(plans.findByExhibition_IdAndPlanId(1L,"P-9")).thenReturn(Optional.of(plan(itb,5L,"P-9",LocalDate.of(2027,1,1),LocalDate.of(2027,12,31),FinancialPlanStatus.DRAFT)));assertThrows(FinancialPlanConflictException.class,()->service.recordImportedDraft(command("P-9","1","1",LocalDate.now(),LocalDate.now())));}
    @Test void samePlanIdCanExistForAnotherExhibition(){when(exhibitions.findByCode("DEMO-A")).thenReturn(Optional.of(demo));when(plans.findByExhibition_IdAndPlanId(2L,"SHARED-ID")).thenReturn(Optional.empty());var c=new FinancialPlanImportCommand("DEMO-A","SHARED-ID",BigDecimal.ONE,BigDecimal.ZERO,LocalDate.now(),LocalDate.now());assertEquals(2L,service.recordImportedDraft(c).exhibitionId());}
    @Test void inheritsExhibitionIdentityAndSyntheticClassification(){var response=service.recordImportedDraft(command("P-10","1","1",LocalDate.now(),LocalDate.now()));assertEquals(1L,response.exhibitionId());assertTrue(response.financialDataSynthetic());}
    @Test void multipleApprovedExactPeriodPlansRemainAmbiguousAndBlockAchievement(){var start=LocalDate.of(2027,1,1);var end=LocalDate.of(2027,12,31);var one=plan(itb,11L,"A",start,end,FinancialPlanStatus.APPROVED);var two=plan(itb,12L,"B",start,end,FinancialPlanStatus.APPROVED);when(plans.findAllByExhibition_IdAndStatusOrderById(1L,FinancialPlanStatus.APPROVED)).thenReturn(List.of(one,two));var result=service.resolve(1L,start,end,null);assertEquals("AMBIGUOUS",result.resolution());assertTrue(result.financialPlanAchievementBlocked());assertNull(result.selectedPlan());assertEquals(2,result.matchingApprovedPlans().size());}
    @Test void explicitSelectionMustBeOneOfTheMatchingApprovedPlans(){var start=LocalDate.of(2027,1,1);var end=LocalDate.of(2027,12,31);var one=plan(itb,11L,"A",start,end,FinancialPlanStatus.APPROVED);var two=plan(itb,12L,"B",start,end,FinancialPlanStatus.APPROVED);when(plans.findAllByExhibition_IdAndStatusOrderById(1L,FinancialPlanStatus.APPROVED)).thenReturn(List.of(one,two));assertEquals("SELECTED",service.resolve(1L,start,end,12L).resolution());assertEquals(12L,service.resolve(1L,start,end,12L).selectedPlan().id());assertThrows(FinancialPlanValidationException.class,()->service.resolve(1L,start,end,999L));}
    @Test void oneMatchingApprovedPlanIsUniqueButDraftIsNotEligible(){var start=LocalDate.of(2027,1,1);var end=LocalDate.of(2027,12,31);var one=plan(itb,11L,"A",start,end,FinancialPlanStatus.APPROVED);when(plans.findAllByExhibition_IdAndStatusOrderById(1L,FinancialPlanStatus.APPROVED)).thenReturn(List.of(one));assertEquals("UNIQUE",service.resolve(1L,start,end,null).resolution());}
    @Test void noExactMatchIsReportedWithoutSelectingMismatchedPlan(){var plan=plan(itb,11L,"A",LocalDate.of(2027,1,1),LocalDate.of(2027,6,30),FinancialPlanStatus.APPROVED);when(plans.findAllByExhibition_IdAndStatusOrderById(1L,FinancialPlanStatus.APPROVED)).thenReturn(List.of(plan));var result=service.resolve(1L,LocalDate.of(2027,1,1),LocalDate.of(2027,12,31),null);assertEquals("PERIOD_MISMATCH",result.resolution());assertNull(result.selectedPlan());assertTrue(result.financialPlanAchievementBlocked());}
    @Test void onlyDraftApprovalRouteIsExposedForPlanWrites(){for(Method m:FinancialPlanController.class.getDeclaredMethods()){PostMapping post=m.getAnnotation(PostMapping.class);if(post!=null)assertTrue(Arrays.asList(post.value()).contains("/api/financial-plans/{planDatabaseId}/approve"));assertNull(m.getAnnotation(PutMapping.class));assertNull(m.getAnnotation(PatchMapping.class));assertNull(m.getAnnotation(DeleteMapping.class));}}
    @Test void noPlanDeleteServiceMethodExists(){assertTrue(Arrays.stream(FinancialPlanService.class.getDeclaredMethods()).noneMatch(m->m.getName().toLowerCase(Locale.ROOT).contains("delete")));}

    private FinancialPlanImportCommand command(String id,String revenue,String expenses,LocalDate start,LocalDate end){return new FinancialPlanImportCommand("ITB-2027",id,new BigDecimal(revenue),new BigDecimal(expenses),start,end);}
    private Exhibition exhibition(Long id,String code,boolean synthetic){Exhibition e=new Exhibition();e.setCode(code);e.setName(code);e.setFinancialDataSynthetic(synthetic);try{var f=Exhibition.class.getDeclaredField("id");f.setAccessible(true);f.set(e,id);}catch(ReflectiveOperationException ex){throw new RuntimeException(ex);}return e;}
    private FinancialPlan plan(Exhibition e,Long id,String planId,LocalDate start,LocalDate end,FinancialPlanStatus status){FinancialPlan p=new FinancialPlan(e,planId,new BigDecimal("20.00"),new BigDecimal("10.00"),start,end,Instant.now());if(status==FinancialPlanStatus.APPROVED)p.approve();try{var f=FinancialPlan.class.getDeclaredField("id");f.setAccessible(true);f.set(p,id);}catch(ReflectiveOperationException ex){throw new RuntimeException(ex);}return p;}
}
