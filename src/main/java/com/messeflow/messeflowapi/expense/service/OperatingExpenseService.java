package com.messeflow.messeflowapi.expense.service;

import com.messeflow.messeflowapi.exhibition.catalogue.SupportedExhibitions;
import com.messeflow.messeflowapi.exhibition.entity.Exhibition;
import com.messeflow.messeflowapi.exhibition.repository.ExhibitionRepository;
import com.messeflow.messeflowapi.expense.dto.*;
import com.messeflow.messeflowapi.expense.entity.*;
import com.messeflow.messeflowapi.expense.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.util.*;

@Service
@Transactional(readOnly=true)
public class OperatingExpenseService {
    private static final BigDecimal ZERO = BigDecimal.ZERO.setScale(2);
    private final OperatingExpenseRepository expenses;
    private final ExpenseAllocationRepository allocations;
    private final ExpensePeriodDistributionRepository periodDistributions;
    private final ExhibitionRepository exhibitions;

    public OperatingExpenseService(OperatingExpenseRepository expenses, ExpenseAllocationRepository allocations,
                                   ExpensePeriodDistributionRepository periodDistributions,
                                   ExhibitionRepository exhibitions) {
        this.expenses=expenses; this.allocations=allocations; this.periodDistributions=periodDistributions; this.exhibitions=exhibitions;
    }

    public List<OperatingExpenseResponse> findByExhibition(Long exhibitionId) {
        requireExhibition(exhibitionId);
        return expenses.findAllByExhibition_IdOrderById(exhibitionId).stream().map(OperatingExpenseResponse::from).toList();
    }
    public OperatingExpenseResponse findById(Long id) {
        return expenses.findById(id).map(OperatingExpenseResponse::from).orElseThrow(()->new ExpenseNotFoundException(id));
    }
    public List<ExpenseAllocationResponse> findAllocationRevisions(Long expenseId) {
        requireExpense(expenseId);
        return allocations.findAllByOperatingExpense_IdOrderByRevisionNumber(expenseId).stream().map(ExpenseAllocationResponse::from).toList();
    }
    public List<ExpenseAllocationResponse> findSharedAllocationsForExhibition(Long exhibitionId) {
        requireExhibition(exhibitionId);
        Map<Long,ExpenseAllocation> latestByExpense=new LinkedHashMap<>();
        for(ExpenseAllocation candidate:allocations.findAllByPortions_Exhibition_Id(exhibitionId)) {
            Long sourceId=candidate.getOperatingExpense().getId();
            ExpenseAllocation latest=allocations.findTopByOperatingExpense_IdOrderByRevisionNumberDesc(sourceId).orElse(null);
            if(latest!=null&&latest.getPortions().stream().anyMatch(p->p.getExhibition().getId().equals(exhibitionId))) latestByExpense.put(sourceId,latest);
        }
        return latestByExpense.values().stream().map(a->ExpenseAllocationResponse.forExhibition(a,exhibitionId)).toList();
    }
    public List<ExpensePeriodDistributionResponse> findPeriodAllocationRevisions(Long expenseId) {
        requireExpense(expenseId);
        return periodDistributions.findAllByExpense_IdOrderByRevisionNumber(expenseId).stream().map(ExpensePeriodDistributionResponse::from).toList();
    }

    public ExpensePeriodSummary summarize(Long exhibitionId, LocalDate start, LocalDate end) {
        requireExhibition(exhibitionId);
        if(start==null||end==null||end.isBefore(start)) throw new ExpenseValidationException("period","periodStart and periodEnd are required and periodEnd must not precede periodStart");
        BigDecimal confirmed=ZERO, pendingConfirmation=ZERO, pendingAllocation=ZERO;
        int confirmedCount=0, pendingConfirmationCount=0, pendingAllocationCount=0;
        boolean incomplete=false;
        for(OperatingExpense expense:expenses.findAllByExhibition_IdOrderById(exhibitionId)) {
            LocalDate effectiveStart=expense.getServiceStartDate(), effectiveEnd=expense.getServiceEndDate();
            if((expense.getTransactionType()==ExpenseTransactionType.Refund||expense.getTransactionType()==ExpenseTransactionType.Correction)
                    && expense.getOriginalExpense()!=null) {
                effectiveStart=expense.getOriginalExpense().getServiceStartDate(); effectiveEnd=expense.getOriginalExpense().getServiceEndDate();
            }
            if(effectiveStart.isAfter(end)||effectiveEnd.isBefore(start)) continue;
            boolean contained=!effectiveStart.isBefore(start)&&!effectiveEnd.isAfter(end);
            ExpensePeriodDistribution latestPeriod=periodDistributions.findTopByExpense_IdOrderByRevisionNumberDesc(expense.getId()).orElse(null);
            if(latestPeriod!=null) {
                for(ExpensePeriodPortion portion:latestPeriod.getPortions()) {
                    if(portion.getPeriodStart().isAfter(end)||portion.getPeriodEnd().isBefore(start)) continue;
                    boolean periodContained=!portion.getPeriodStart().isBefore(start)&&!portion.getPeriodEnd().isAfter(end);
                    if(latestPeriod.getStatus()==AllocationStatus.CONFIRMED&&expense.getStatus()==ExpenseStatus.CONFIRMED_ELIGIBLE&&periodContained&&portion.getAllocatedAmount()!=null) { confirmed=confirmed.add(portion.getAllocatedAmount()); confirmedCount++; }
                    else {
                        incomplete=true;
                        if(latestPeriod.getStatus()!=AllocationStatus.CONFIRMED&&portion.getAllocatedAmount()!=null) { pendingAllocation=pendingAllocation.add(portion.getAllocatedAmount()); pendingAllocationCount++; }
                    }
                    if(latestPeriod.getStatus()!=AllocationStatus.CONFIRMED) incomplete=true;
                }
                continue;
            }
            ExpenseAllocation latest=allocations.findTopByOperatingExpense_IdOrderByRevisionNumberDesc(expense.getId()).orElse(null);
            if(latest!=null) {
                incomplete |= latest.getStatus()!=AllocationStatus.CONFIRMED || !contained;
                for(ExpenseAllocationPortion portion:latest.getPortions()) if(portion.getExhibition().getId().equals(exhibitionId)) {
                    if(latest.getStatus()==AllocationStatus.CONFIRMED&&contained&&portion.getAllocatedAmount()!=null) { confirmed=confirmed.add(portion.getAllocatedAmount()); confirmedCount++; }
                    else if(latest.getStatus()!=AllocationStatus.CONFIRMED&&portion.getAllocatedAmount()!=null) { pendingAllocation=pendingAllocation.add(portion.getAllocatedAmount()); pendingAllocationCount++; }
                }
                continue;
            }
            if(!contained) { incomplete=true; continue; }
            switch(expense.getStatus()) {
                case CONFIRMED_ELIGIBLE -> { confirmed=confirmed.add(expense.getAmount()); confirmedCount++; }
                case PENDING_CONFIRMATION, PENDING_CLOSED_PERIOD_REVIEW -> { pendingConfirmation=pendingConfirmation.add(expense.getAmount()); pendingConfirmationCount++; incomplete=true; }
                case PENDING_ALLOCATION -> { pendingAllocation=pendingAllocation.add(expense.getAmount()); pendingAllocationCount++; incomplete=true; }
            }
        }
        Set<Long> sourceExpenseIds=expenses.findAllByExhibition_IdOrderById(exhibitionId).stream().map(OperatingExpense::getId).collect(java.util.stream.Collectors.toSet());
        Set<Long> handledAllocationIds=new HashSet<>();
        for(ExpenseAllocation candidate:allocations.findAllByPortions_Exhibition_Id(exhibitionId)) {
            OperatingExpense source=candidate.getOperatingExpense();
            if(sourceExpenseIds.contains(source.getId())) continue;
            ExpenseAllocation latest=allocations.findTopByOperatingExpense_IdOrderByRevisionNumberDesc(source.getId()).orElse(null);
            if(latest==null||!handledAllocationIds.add(latest.getId())) continue;
            boolean contained=!source.getServiceStartDate().isBefore(start)&&!source.getServiceEndDate().isAfter(end);
            boolean overlaps=!source.getServiceStartDate().isAfter(end)&&!source.getServiceEndDate().isBefore(start);
            if(!overlaps) continue;
            for(ExpenseAllocationPortion portion:latest.getPortions()) if(portion.getExhibition().getId().equals(exhibitionId)) {
                if(latest.getStatus()==AllocationStatus.CONFIRMED&&source.getStatus()==ExpenseStatus.CONFIRMED_ELIGIBLE&&contained&&portion.getAllocatedAmount()!=null) { confirmed=confirmed.add(portion.getAllocatedAmount()); confirmedCount++; }
                else { incomplete=true; if(latest.getStatus()!=AllocationStatus.CONFIRMED&&portion.getAllocatedAmount()!=null) { pendingAllocation=pendingAllocation.add(portion.getAllocatedAmount()); pendingAllocationCount++; } }
            }
        }
        return new ExpensePeriodSummary(exhibitionId,start,end,confirmedCount==0?null:confirmed,
                pendingConfirmationCount==0?null:pendingConfirmation,pendingAllocationCount==0?null:pendingAllocation,incomplete);
    }

    /** Called by the future shared workbook import service; no public individual write endpoint exists. */
    @Transactional
    public OperatingExpenseResponse recordImported(ExpenseImportCommand command, ExpenseStatus initialStatus) {
        if(command==null) throw new ExpenseValidationException("request","Operating Expense import data is required");
        if(initialStatus==null) throw new ExpenseValidationException("status","Initial recognition status is required");
        String exhibitionCode=trim(command.exhibitionCode());
        if(!SupportedExhibitions.containsCode(exhibitionCode)) throw new ExpenseValidationException("exhibitionCode","Unknown Exhibition code");
        Exhibition exhibition=exhibitions.findByCode(exhibitionCode).orElseThrow(()->new ExpenseValidationException("exhibitionCode","Unknown Exhibition code"));
        String transactionId=required(command.transactionId(),"transactionId",Integer.MAX_VALUE);
        String key=normalizeId(transactionId);
        if(expenses.findByExhibition_IdAndTransactionIdKey(exhibition.getId(),key).isPresent()) throw new ExpenseConflictException("Transaction ID already exists for this Exhibition; existing data is not overwritten");
        ExpenseTransactionType type;
        try { type=ExpenseTransactionType.valueOf(required(command.transactionType(),"transactionType",20)); }
        catch(IllegalArgumentException ex) { throw new ExpenseValidationException("transactionType","Transaction Type must be Standard, Refund, Correction, or Other"); }
        boolean adjustment=type==ExpenseTransactionType.Refund||type==ExpenseTransactionType.Correction;
        if(initialStatus==ExpenseStatus.PENDING_CLOSED_PERIOD_REVIEW&&!adjustment) throw new ExpenseValidationException("status","Closed-period review applies only to Refund or Correction");
        String category=required(command.category(),"category",100);
        if(!ExpenseCategory.isApproved(category)) throw new ExpenseValidationException("category","Category must be one of the approved OPEX categories");
        String description=required(command.description(),"description",500);
        BigDecimal amount=command.amount();
        if(amount==null) throw new ExpenseValidationException("amount","Amount is required");
        if(amount.scale()>2) throw new ExpenseValidationException("amount","Amount may have at most two decimal places");
        if(amount.signum()==0||(!adjustment&&amount.signum()<0)) throw new ExpenseValidationException("amount",adjustment?"Refund and Correction amounts cannot be zero":"Standard and Other amounts must be positive");
        if(command.serviceStartDate()==null) throw new ExpenseValidationException("serviceStartDate","Service Start Date is required");
        if(command.serviceEndDate()==null) throw new ExpenseValidationException("serviceEndDate","Service End Date is required");
        if(command.serviceEndDate().isBefore(command.serviceStartDate())) throw new ExpenseValidationException("serviceEndDate","Service End Date cannot precede Service Start Date");
        String customer=optional(command.customer(),"customer",150), partner=optional(command.partner(),"partner",150), supplier=optional(command.supplier(),"supplier",150);
        String otherExplanation=optional(command.otherExplanation(),"otherExplanation",250);
        if((type==ExpenseTransactionType.Other||ExpenseCategory.OTHER.equals(category))&&(otherExplanation==null||otherExplanation.isBlank()))
            throw new ExpenseValidationException("otherExplanation","Other Explanation is required for Other transactions or category");
        String originalId=unbounded(command.originalTransactionId()), reason=unbounded(command.correctionReason());
        OperatingExpense original=null;
        if(adjustment) {
            if(originalId==null||originalId.isBlank()) throw new ExpenseValidationException("originalTransactionId","Original Transaction ID is required for Refund and Correction");
            if(reason==null||reason.isBlank()) throw new ExpenseValidationException("correctionReason","Correction Reason must not be blank");
            original=expenses.findByExhibition_IdAndTransactionIdKey(exhibition.getId(),normalizeId(originalId))
                    .orElseThrow(()->new ExpenseValidationException("originalTransactionId","Original operation must exist in the same Exhibition"));
        }
        OperatingExpense entity=new OperatingExpense(exhibition,transactionId,key,type,description,category,amount.setScale(2),
                command.serviceStartDate(),command.serviceEndDate(),customer,partner,supplier,originalId,original,reason,
                otherExplanation,unbounded(command.evidenceReferenceOrDescription()),initialStatus,Instant.now());
        return OperatingExpenseResponse.from(expenses.save(entity));
    }

    @Transactional
    public OperatingExpenseResponse confirm(Long expenseId,String evidenceReferenceOrDescription) {
        OperatingExpense expense=requireExpense(expenseId);
        if(expense.getStatus()!=ExpenseStatus.PENDING_CONFIRMATION&&expense.getStatus()!=ExpenseStatus.PENDING_CLOSED_PERIOD_REVIEW)
            throw new ExpenseConflictException("Only an expense pending confirmation can use this transition");
        expense.confirm(requireEvidence(evidenceReferenceOrDescription)); return OperatingExpenseResponse.from(expense);
    }

    /** Creates a retained period-allocation revision from explicit actual-use evidence; never splits evenly by calendar. */
    @Transactional
    public ExpensePeriodDistributionResponse proposePeriodAllocation(Long expenseId,String calculationBasis,List<PeriodAllocationInput> inputs) {
        OperatingExpense expense=requireExpense(expenseId);
        if(allocations.findTopByOperatingExpense_IdOrderByRevisionNumberDesc(expenseId).isPresent())
            throw new ExpenseValidationException("allocation","Shared-exhibition and multi-period allocation cannot be combined in this MVP without an approved two-axis rule");
        String basis=unbounded(calculationBasis);
        if(basis==null||basis.isBlank()) throw new ExpenseValidationException("calculationBasis","A description of the supportable actual-use basis is required");
        if(inputs==null||inputs.isEmpty()) throw new ExpenseValidationException("portions","Actual-use portions are required");
        BigDecimal total=BigDecimal.ZERO; boolean missing=false; LocalDate expected=expense.getServiceStartDate();
        for(int i=0;i<inputs.size();i++) {
            PeriodAllocationInput portion=inputs.get(i);
            if(portion==null||portion.periodStart()==null||portion.periodEnd()==null) throw new ExpenseValidationException("portions["+i+"].period","Period start and end are required");
            if(portion.periodEnd().isBefore(portion.periodStart())) throw new ExpenseValidationException("portions["+i+"].periodEnd","Period end cannot precede period start");
            if(!portion.periodStart().equals(expected)||portion.periodEnd().isAfter(expense.getServiceEndDate()))
                throw new ExpenseValidationException("portions["+i+"].period","Periods must cover the service interval once, consecutively, without gaps or overlap");
            expected=portion.periodEnd().plusDays(1);
            if(portion.actualUseValue()==null) missing=true;
            else if(portion.actualUseValue().signum()<0) throw new ExpenseValidationException("portions["+i+"].actualUseValue","Actual-use values must be non-negative");
            else total=total.add(portion.actualUseValue());
        }
        if(!expected.equals(expense.getServiceEndDate().plusDays(1))) throw new ExpenseValidationException("portions","Periods must cover the complete service interval");
        boolean enough=!missing&&total.signum()>0;
        int revision=periodDistributions.findAllByExpense_IdOrderByRevisionNumber(expenseId).size()+1;
        ExpensePeriodDistribution distribution=new ExpensePeriodDistribution(expense,revision,basis,enough?AllocationStatus.PROPOSED:AllocationStatus.PENDING_ALLOCATION,Instant.now());
        List<BigDecimal> values=inputs.stream().map(PeriodAllocationInput::actualUseValue).toList();
        List<BigDecimal> amounts=enough?calculatePortions(expense.getAmount(),values,total):Collections.nCopies(inputs.size(),null);
        for(int i=0;i<inputs.size();i++) distribution.addPortion(new ExpensePeriodPortion(inputs.get(i).periodStart(),inputs.get(i).periodEnd(),values.get(i),amounts.get(i)));
        return ExpensePeriodDistributionResponse.from(periodDistributions.save(distribution));
    }
    @Transactional
    public ExpensePeriodDistributionResponse confirmPeriodAllocation(Long distributionId) {
        ExpensePeriodDistribution d=periodDistributions.findById(distributionId).orElseThrow(()->new ExpenseAllocationNotFoundException(distributionId));
        if(d.getStatus()!=AllocationStatus.PROPOSED) throw new ExpenseConflictException("Only a calculated period allocation can be confirmed");
        if(d.getExpense().getStatus()!=ExpenseStatus.CONFIRMED_ELIGIBLE) throw new ExpenseConflictException("The source expense must be confirmed before its period allocation");
        d.confirm(); return ExpensePeriodDistributionResponse.from(d);
    }
    @Transactional
    public ExpensePeriodDistributionResponse rejectPeriodAllocation(Long distributionId) {
        ExpensePeriodDistribution d=periodDistributions.findById(distributionId).orElseThrow(()->new ExpenseAllocationNotFoundException(distributionId));
        if(d.getStatus()!=AllocationStatus.PROPOSED) throw new ExpenseConflictException("Only a calculated period allocation can be rejected");
        d.reject(); return ExpensePeriodDistributionResponse.from(d);
    }

    /** Creates a retained allocation proposal revision. Missing/zero total driver data remains Pending Allocation. */
    @Transactional
    public ExpenseAllocationResponse proposeSharedAllocation(Long expenseId,AllocationDriver driver,List<AllocationInput> inputs) {
        OperatingExpense expense=requireExpense(expenseId);
        if(periodDistributions.findTopByExpense_IdOrderByRevisionNumberDesc(expenseId).isPresent())
            throw new ExpenseValidationException("allocation","Shared-exhibition and multi-period allocation cannot be combined in this MVP without an approved two-axis rule");
        if(driver==null) throw new ExpenseValidationException("driver","An allocation driver is required");
        if(inputs==null||inputs.isEmpty()) throw new ExpenseValidationException("portions","At least one destination Exhibition is required");
        List<Exhibition> destinations=new ArrayList<>(); Set<Long> seen=new HashSet<>(); BigDecimal total=BigDecimal.ZERO; boolean missing=false;
        for(int i=0;i<inputs.size();i++) {
            AllocationInput input=inputs.get(i);
            if(input==null||input.exhibitionId()==null) throw new ExpenseValidationException("portions["+i+"].exhibitionId","Destination Exhibition is required");
            if(!seen.add(input.exhibitionId())) throw new ExpenseValidationException("portions["+i+"].exhibitionId","Destination Exhibition must not be repeated");
            Exhibition destination=requireExhibition(input.exhibitionId()); destinations.add(destination);
            if(input.driverValue()==null) missing=true;
            else if(input.driverValue().signum()<0) throw new ExpenseValidationException("portions["+i+"].driverValue","Driver values must be non-negative");
            else total=total.add(input.driverValue());
        }
        boolean enough=!missing&&total.signum()>0;
        AllocationStatus status=enough?AllocationStatus.PROPOSED:AllocationStatus.PENDING_ALLOCATION;
        int revision=allocations.findAllByOperatingExpense_IdOrderByRevisionNumber(expenseId).size()+1;
        ExpenseAllocation proposal=new ExpenseAllocation(expense,revision,driver,status,Instant.now());
        List<BigDecimal> values=inputs.stream().map(AllocationInput::driverValue).toList();
        List<BigDecimal> portions=enough?calculatePortions(expense.getAmount(),values,total):Collections.nCopies(inputs.size(),null);
        for(int i=0;i<inputs.size();i++) proposal.addPortion(new ExpenseAllocationPortion(destinations.get(i),values.get(i),portions.get(i)));
        return ExpenseAllocationResponse.from(allocations.save(proposal));
    }

    @Transactional
    public ExpenseAllocationResponse confirmAllocation(Long allocationId) {
        ExpenseAllocation allocation=allocations.findById(allocationId).orElseThrow(()->new ExpenseAllocationNotFoundException(allocationId));
        if(allocation.getStatus()!=AllocationStatus.PROPOSED) throw new ExpenseConflictException("Only a calculated allocation proposal can be confirmed");
        if(allocation.getOperatingExpense().getStatus()!=ExpenseStatus.CONFIRMED_ELIGIBLE)
            throw new ExpenseConflictException("The source expense must be confirmed before its allocation");
        allocation.confirm(); return ExpenseAllocationResponse.from(allocation);
    }
    @Transactional
    public ExpenseAllocationResponse rejectAllocation(Long allocationId) {
        ExpenseAllocation allocation=allocations.findById(allocationId).orElseThrow(()->new ExpenseAllocationNotFoundException(allocationId));
        if(allocation.getStatus()!=AllocationStatus.PROPOSED) throw new ExpenseConflictException("Only a calculated allocation proposal can be rejected");
        allocation.reject(); return ExpenseAllocationResponse.from(allocation);
    }

    private static List<BigDecimal> calculatePortions(BigDecimal amount,List<BigDecimal> weights,BigDecimal total) {
        List<BigDecimal> result=new ArrayList<>(); BigDecimal sum=BigDecimal.ZERO.setScale(2); int largest=0;
        for(int i=0;i<weights.size();i++) {
            BigDecimal part=amount.multiply(weights.get(i)).divide(total,2,RoundingMode.HALF_UP);
            result.add(part); sum=sum.add(part);
            if(part.abs().compareTo(result.get(largest).abs())>0) largest=i;
        }
        result.set(largest,result.get(largest).add(amount.setScale(2).subtract(sum)));
        return List.copyOf(result);
    }
    private OperatingExpense requireExpense(Long id){return expenses.findById(id).orElseThrow(()->new ExpenseNotFoundException(id));}
    private Exhibition requireExhibition(Long id){return exhibitions.findById(id).filter(e->SupportedExhibitions.containsCode(e.getCode())).orElseThrow(()->new com.messeflow.messeflowapi.exhibition.service.ExhibitionNotFoundException(id));}
    private static String trim(String s){return s==null?null:s.trim();}
    private static String required(String value,String field,int max){String v=trim(value);if(v==null||v.isEmpty())throw new ExpenseValidationException(field,field+" is required");if(v.length()>max)throw new ExpenseValidationException(field,field+" exceeds maximum length "+max);return v;}
    private static String optional(String value,String field,int max){String v=trim(value);if(v!=null&&v.isEmpty())return null;if(v!=null&&v.length()>max)throw new ExpenseValidationException(field,field+" exceeds maximum length "+max);return v;}
    private static String unbounded(String value){return value==null?null:value.trim();}
    private static String requireEvidence(String value){String v=unbounded(value);if(v==null||v.isBlank())throw new ExpenseValidationException("evidenceReferenceOrDescription","Supporting evidence reference or description is required to confirm");return v;}
    private static String normalizeId(String id){return id.trim().replaceAll("\\s+"," ").toLowerCase(Locale.ROOT);}
}
