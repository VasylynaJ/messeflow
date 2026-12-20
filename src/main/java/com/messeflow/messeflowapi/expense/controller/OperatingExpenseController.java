package com.messeflow.messeflowapi.expense.controller;

import com.messeflow.messeflowapi.expense.dto.*;
import com.messeflow.messeflowapi.expense.service.OperatingExpenseService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;
import java.util.List;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import com.messeflow.messeflowapi.expense.service.AllocationInput;
import com.messeflow.messeflowapi.expense.entity.AllocationDriver;

@RestController
public class OperatingExpenseController {
    public record ConfirmationRequest(@NotBlank @Size(max=2000) String evidenceReferenceOrDescription) { }
    public record SharedAllocationRequest(AllocationDriver driver, List<AllocationInput> portions) { }
    private final OperatingExpenseService service;
    public OperatingExpenseController(OperatingExpenseService service){this.service=service;}
    @GetMapping("/api/exhibitions/{exhibitionId}/expenses")
    public List<OperatingExpenseResponse> findByExhibition(@PathVariable Long exhibitionId){return service.findByExhibition(exhibitionId);}
    @GetMapping("/api/expenses/{expenseId}")
    public OperatingExpenseResponse findById(@PathVariable Long expenseId){return service.findById(expenseId);}
    @GetMapping("/api/exhibitions/{exhibitionId}/expenses/summary")
    public ExpensePeriodSummary summarize(@PathVariable Long exhibitionId,
            @RequestParam @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate periodStart,
            @RequestParam @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate periodEnd){
        return service.summarize(exhibitionId,periodStart,periodEnd);
    }
    @GetMapping("/api/expenses/{expenseId}/allocations")
    public List<ExpenseAllocationResponse> findAllocationRevisions(@PathVariable Long expenseId){return service.findAllocationRevisions(expenseId);}
    @GetMapping("/api/expenses/{expenseId}/period-allocations")
    public List<ExpensePeriodDistributionResponse> findPeriodAllocationRevisions(@PathVariable Long expenseId){return service.findPeriodAllocationRevisions(expenseId);}
    @GetMapping("/api/exhibitions/{exhibitionId}/expenses/shared-allocations")
    public List<ExpenseAllocationResponse> findSharedAllocations(@PathVariable Long exhibitionId){return service.findSharedAllocationsForExhibition(exhibitionId);}

    @PostMapping("/api/expenses/{expenseId}/confirm")
    public OperatingExpenseResponse confirm(@PathVariable Long expenseId,@Valid @RequestBody ConfirmationRequest request){
        return service.confirm(expenseId,request.evidenceReferenceOrDescription());
    }

    @PostMapping("/api/expenses/{expenseId}/allocations")
    public ExpenseAllocationResponse proposeSharedAllocation(@PathVariable Long expenseId,@RequestBody SharedAllocationRequest request){
        return service.proposeSharedAllocation(expenseId,request==null?null:request.driver(),request==null?null:request.portions());
    }

    @PostMapping("/api/expense-allocations/{allocationId}/confirm")
    public ExpenseAllocationResponse confirmAllocation(@PathVariable Long allocationId){return service.confirmAllocation(allocationId);}

    @PostMapping("/api/expense-allocations/{allocationId}/reject")
    public ExpenseAllocationResponse rejectAllocation(@PathVariable Long allocationId){return service.rejectAllocation(allocationId);}
}
