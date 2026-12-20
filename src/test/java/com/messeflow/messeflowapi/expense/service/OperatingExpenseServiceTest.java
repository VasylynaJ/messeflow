package com.messeflow.messeflowapi.expense.service;

import com.messeflow.messeflowapi.exhibition.entity.Exhibition;
import com.messeflow.messeflowapi.exhibition.repository.ExhibitionRepository;
import com.messeflow.messeflowapi.expense.controller.OperatingExpenseController;
import com.messeflow.messeflowapi.expense.entity.*;
import com.messeflow.messeflowapi.expense.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.bind.annotation.*;
import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Instant;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class OperatingExpenseServiceTest {
    OperatingExpenseRepository expenses; ExpenseAllocationRepository allocations; ExpensePeriodDistributionRepository periodDistributions; ExhibitionRepository exhibitions;
    OperatingExpenseService service; Exhibition itb,a,b;
    @BeforeEach void setup(){
        expenses=mock(OperatingExpenseRepository.class); allocations=mock(ExpenseAllocationRepository.class); periodDistributions=mock(ExpensePeriodDistributionRepository.class); exhibitions=mock(ExhibitionRepository.class);
        service=new OperatingExpenseService(expenses,allocations,periodDistributions,exhibitions);
        itb=exhibition(1L,"ITB-2027",true); a=exhibition(2L,"DEMO-A",true); b=exhibition(3L,"DEMO-B",true);
        when(exhibitions.findByCode("ITB-2027")).thenReturn(Optional.of(itb));
        when(exhibitions.findById(1L)).thenReturn(Optional.of(itb)); when(exhibitions.findById(2L)).thenReturn(Optional.of(a)); when(exhibitions.findById(3L)).thenReturn(Optional.of(b));
        when(expenses.save(any())).thenAnswer(i->i.getArgument(0)); when(allocations.save(any())).thenAnswer(i->i.getArgument(0));
        when(periodDistributions.save(any())).thenAnswer(i->i.getArgument(0));
        when(expenses.findAllByExhibition_IdOrderById(1L)).thenReturn(List.of());
        when(allocations.findAllByOperatingExpense_IdOrderByRevisionNumber(anyLong())).thenReturn(List.of());
        when(periodDistributions.findAllByExpense_IdOrderByRevisionNumber(anyLong())).thenReturn(List.of());
    }
    @Test void acceptsStandardExpense(){assertEquals("Standard",record(command("Standard",ExpenseCategory.VENUE_FACILITIES,"100.00",null,null,null)).transactionType());}
    @Test void acceptsOtherWithExplanation(){assertEquals("Miscellaneous",record(command("Other",ExpenseCategory.VENUE_FACILITIES,"10",null,null,"Miscellaneous")).otherExplanation());}
    @Test void rejectsZeroAmount(){assertThrows(ExpenseValidationException.class,()->record(command("Standard",ExpenseCategory.VENUE_FACILITIES,"0",null,null,null)));}
    @Test void rejectsNegativeStandard(){assertThrows(ExpenseValidationException.class,()->record(command("Standard",ExpenseCategory.VENUE_FACILITIES,"-1",null,null,null)));}
    @Test void rejectsDateRangeInReverse(){ExpenseImportCommand c=command("Standard",ExpenseCategory.VENUE_FACILITIES,"10",null,null,null);var bad=new ExpenseImportCommand(c.exhibitionCode(),c.transactionId(),c.transactionType(),c.description(),c.category(),c.amount(),LocalDate.of(2027,4,2),LocalDate.of(2027,4,1),null,null,null,null,null,null,null);assertThrows(ExpenseValidationException.class,()->service.recordImported(bad,ExpenseStatus.CONFIRMED_ELIGIBLE));}
    @Test void rejectsMissingRequiredFields(){var c=new ExpenseImportCommand("ITB-2027"," ","Standard","D",ExpenseCategory.VENUE_FACILITIES,BigDecimal.ONE,LocalDate.now(),LocalDate.now(),null,null,null,null,null,null,null);assertThrows(ExpenseValidationException.class,()->service.recordImported(c,ExpenseStatus.CONFIRMED_ELIGIBLE));}
    @Test void rejectsUnknownCategory(){assertThrows(ExpenseValidationException.class,()->record(command("Standard","Other", "10",null,null,null)));}
    @Test void rejectsUnknownTransactionType(){assertThrows(ExpenseValidationException.class,()->record(command("Exceptional",ExpenseCategory.VENUE_FACILITIES,"10",null,null,null)));}
    @Test void acceptsRefundWhenOriginalExistsInSameExhibition(){when(expenses.findByExhibition_IdAndTransactionIdKey(1L,"orig")).thenReturn(Optional.of(original(itb,"ORIG")));assertEquals("Refund",record(command("Refund",ExpenseCategory.VENUE_FACILITIES,"-4","ORIG","reason",null)).transactionType());}
    @Test void rejectsRefundMissingOriginal(){assertThrows(ExpenseValidationException.class,()->record(command("Refund",ExpenseCategory.VENUE_FACILITIES,"-4",null,"reason",null)));}
    @Test void rejectsOriginalNotFoundInSameExhibition(){when(expenses.findByExhibition_IdAndTransactionIdKey(1L,"orig")).thenReturn(Optional.empty());assertThrows(ExpenseValidationException.class,()->record(command("Correction",ExpenseCategory.VENUE_FACILITIES,"4","ORIG","reason",null)));}
    @Test void rejectsBlankCorrectionReason(){when(expenses.findByExhibition_IdAndTransactionIdKey(1L,"orig")).thenReturn(Optional.of(original(itb,"ORIG")));assertThrows(ExpenseValidationException.class,()->record(command("Correction",ExpenseCategory.VENUE_FACILITIES,"4","ORIG","  ",null)));}
    @Test void requiresExplanationForOtherCategory(){assertThrows(ExpenseValidationException.class,()->record(command("Standard",ExpenseCategory.OTHER,"10",null,null,null)));}
    @Test void pendingExpenseIsExcludedFromConfirmedSummary(){when(expenses.findAllByExhibition_IdOrderById(1L)).thenReturn(List.of(row(itb,ExpenseStatus.PENDING_CONFIRMATION,"25")));var s=service.summarize(1L,LocalDate.of(2027,3,1),LocalDate.of(2027,3,31));assertNull(s.confirmedExpenses());assertEquals(new BigDecimal("25.00"),s.pendingConfirmationExpenses());assertTrue(s.incomplete());}
    @Test void allocatesSharedExpenseBySelectedDriverAndReconciles(){OperatingExpense source=row(itb,ExpenseStatus.CONFIRMED_ELIGIBLE,"100.00");when(expenses.findById(40L)).thenReturn(Optional.of(source));var result=service.proposeSharedAllocation(40L,AllocationDriver.ACTUAL_USAGE,List.of(new AllocationInput(1L,BigDecimal.ONE),new AllocationInput(2L,BigDecimal.ONE),new AllocationInput(3L,BigDecimal.ONE)));assertEquals(AllocationStatus.PROPOSED.name(),result.status());assertEquals(new BigDecimal("100.00"),result.portions().stream().map(p->p.allocatedAmount()).reduce(BigDecimal.ZERO,BigDecimal::add));}
    @Test void periodAllocationUsesProvidedActualUseAndReconciles(){OperatingExpense source=serviceInterval(itb,ExpenseStatus.CONFIRMED_ELIGIBLE,"100.00");when(expenses.findById(41L)).thenReturn(Optional.of(source));var result=service.proposePeriodAllocation(41L,"Metered use records",List.of(new PeriodAllocationInput(LocalDate.of(2027,3,1),LocalDate.of(2027,3,31),BigDecimal.ONE),new PeriodAllocationInput(LocalDate.of(2027,4,1),LocalDate.of(2027,4,30),new BigDecimal("2"))));assertEquals(AllocationStatus.PROPOSED.name(),result.status());assertEquals(new BigDecimal("100.00"),result.portions().stream().map(p->p.allocatedAmount()).reduce(BigDecimal.ZERO,BigDecimal::add));}
    @Test void periodAllocationDoesNotSplitWhenUsageIsMissing(){OperatingExpense source=serviceInterval(itb,ExpenseStatus.CONFIRMED_ELIGIBLE,"100.00");when(expenses.findById(41L)).thenReturn(Optional.of(source));var result=service.proposePeriodAllocation(41L,"Insufficient meter readings",List.of(new PeriodAllocationInput(LocalDate.of(2027,3,1),LocalDate.of(2027,3,31),null),new PeriodAllocationInput(LocalDate.of(2027,4,1),LocalDate.of(2027,4,30),null)));assertEquals(AllocationStatus.PENDING_ALLOCATION.name(),result.status());assertTrue(result.portions().stream().allMatch(p->p.allocatedAmount()==null));}
    @Test void missingAllocationDriverDataRemainsPendingAllocation(){OperatingExpense source=row(itb,ExpenseStatus.CONFIRMED_ELIGIBLE,"100.00");when(expenses.findById(40L)).thenReturn(Optional.of(source));var result=service.proposeSharedAllocation(40L,AllocationDriver.TIME,List.of(new AllocationInput(1L,null),new AllocationInput(2L,null)));assertEquals(AllocationStatus.PENDING_ALLOCATION.name(),result.status());assertTrue(result.portions().stream().allMatch(p->p.allocatedAmount()==null));}
    @Test void inheritsExhibitionIdentityAndSyntheticClassification(){var saved=record(command("Standard",ExpenseCategory.VENUE_FACILITIES,"1",null,null,null));assertEquals(1L,saved.exhibitionId());assertTrue(saved.financialDataSynthetic());}
    @Test void readQueryReturnsRecords(){when(expenses.findAllByExhibition_IdOrderById(1L)).thenReturn(List.of(row(itb,ExpenseStatus.CONFIRMED_ELIGIBLE,"1")));assertEquals(1,service.findByExhibition(1L).size());}
    @Test void onlyConfirmationAndAllocationWorkflowRoutesAreExposedForExpenseWrites(){
        Set<String> allowed=Set.of("/api/expenses/{expenseId}/confirm","/api/expenses/{expenseId}/allocations","/api/expense-allocations/{allocationId}/confirm","/api/expense-allocations/{allocationId}/reject");
        for(Method m:OperatingExpenseController.class.getDeclaredMethods()){PostMapping post=m.getAnnotation(PostMapping.class);if(post!=null)assertTrue(Arrays.asList(post.value()).stream().anyMatch(allowed::contains));assertNull(m.getAnnotation(PutMapping.class));assertNull(m.getAnnotation(PatchMapping.class));assertNull(m.getAnnotation(DeleteMapping.class));}
    }

    private com.messeflow.messeflowapi.expense.dto.OperatingExpenseResponse record(ExpenseImportCommand c){return service.recordImported(c,ExpenseStatus.CONFIRMED_ELIGIBLE);}
    private ExpenseImportCommand command(String type,String category,String amount,String original,String reason,String explanation){return new ExpenseImportCommand("ITB-2027","TX-"+UUID.randomUUID(),type,"Valid description",category,new BigDecimal(amount),LocalDate.of(2027,3,1),LocalDate.of(2027,3,2),"Customer","Partner","Supplier",original,reason,explanation,null);}
    private Exhibition exhibition(Long id,String code,boolean synthetic){Exhibition e=new Exhibition();e.setCode(code);e.setName(code);e.setFinancialDataSynthetic(synthetic);try{var f=Exhibition.class.getDeclaredField("id");f.setAccessible(true);f.set(e,id);}catch(ReflectiveOperationException ex){throw new RuntimeException(ex);}return e;}
    private OperatingExpense original(Exhibition e,String id){return new OperatingExpense(e,id,id.toLowerCase(Locale.ROOT),ExpenseTransactionType.Standard,"Original",ExpenseCategory.VENUE_FACILITIES,BigDecimal.TEN,LocalDate.of(2027,3,1),LocalDate.of(2027,3,1),null,null,null,null,null,null,null,null,ExpenseStatus.CONFIRMED_ELIGIBLE,Instant.now());}
    private OperatingExpense row(Exhibition e,ExpenseStatus status,String amount){return new OperatingExpense(e,"ROW","row",ExpenseTransactionType.Standard,"Description",ExpenseCategory.VENUE_FACILITIES,new BigDecimal(amount),LocalDate.of(2027,3,1),LocalDate.of(2027,3,2),null,null,null,null,null,null,null,null,status,Instant.now());}
    private OperatingExpense serviceInterval(Exhibition e,ExpenseStatus status,String amount){return new OperatingExpense(e,"MULTI","multi",ExpenseTransactionType.Standard,"Description",ExpenseCategory.VENUE_FACILITIES,new BigDecimal(amount),LocalDate.of(2027,3,1),LocalDate.of(2027,4,30),null,null,null,null,null,null,null,null,status,Instant.now());}
}
