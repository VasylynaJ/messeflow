package com.messeflow.messeflowapi.analytics.service;

import com.messeflow.messeflowapi.analytics.dto.*;
import com.messeflow.messeflowapi.exhibition.catalogue.SupportedExhibitions;
import com.messeflow.messeflowapi.exhibition.entity.Exhibition;
import com.messeflow.messeflowapi.exhibition.repository.ExhibitionRepository;
import com.messeflow.messeflowapi.exhibition.service.ExhibitionNotFoundException;
import com.messeflow.messeflowapi.expense.dto.ExpensePeriodSummary;
import com.messeflow.messeflowapi.expense.service.OperatingExpenseService;
import com.messeflow.messeflowapi.financialplan.dto.FinancialPlanResolution;
import com.messeflow.messeflowapi.financialplan.dto.FinancialPlanResponse;
import com.messeflow.messeflowapi.financialplan.service.FinancialPlanService;
import com.messeflow.messeflowapi.revenue.dto.RevenuePeriodSummary;
import com.messeflow.messeflowapi.revenue.service.RevenueService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.MathContext;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly=true)
public class FinancialAnalyticsService {
    private static final MathContext KPI_MATH = MathContext.DECIMAL128;
    private static final Set<String> PERIOD_TYPES = Set.of("MONTH","QUARTER","FULL_EXHIBITION_PERIOD");
    private final RevenueService revenue;
    private final OperatingExpenseService expenses;
    private final FinancialPlanService plans;
    private final ExhibitionRepository exhibitions;

    public FinancialAnalyticsService(RevenueService revenue,OperatingExpenseService expenses,
            FinancialPlanService plans,ExhibitionRepository exhibitions){
        this.revenue=revenue;this.expenses=expenses;this.plans=plans;this.exhibitions=exhibitions;
    }

    public FinancialAnalyticsResponse analyze(Long exhibitionId,LocalDate start,LocalDate end,String periodType,Long selectedPlanId){
        validatePeriod(start,end);
        if(periodType!=null&&!PERIOD_TYPES.contains(periodType))throw new AnalyticsValidationException("periodType","periodType must be MONTH, QUARTER, or FULL_EXHIBITION_PERIOD");
        Exhibition exhibition=requireExhibition(exhibitionId);
        RevenuePeriodSummary revenueSummary=revenue.summarize(exhibitionId,start,end);
        ExpensePeriodSummary expenseSummary=expenses.summarize(exhibitionId,start,end);
        KpiMetric revenueMetric=revenueMetric(revenueSummary);
        KpiMetric expenseMetric=expenseMetric(expenseSummary);
        KpiMetric profitMetric=operatingProfit(revenueMetric,expenseMetric);

        FinancialPlanResolution resolution=plans.resolve(exhibitionId,start,end,selectedPlanId);
        FinancialPlanResponse plan=resolution.selectedPlan();
        FinancialPlanAchievement achievement=achievement(resolution,profitMetric);
        PlanActualMeasure revenuePlan=plannedActual(revenueMetric.value(),plan==null?null:plan.plannedRevenue(),"REVENUE",resolution);
        PlanActualMeasure expensePlan=plannedActual(expenseMetric.value(),plan==null?null:plan.plannedOperatingExpenses(),"OPEX",resolution);
        PlanActualMeasure profitPlan=plannedActual(profitMetric.value(),plan==null?null:plan.plannedOperatingProfit(),"OPERATING_PROFIT",resolution);
        List<String> warnings=new ArrayList<>();
        addMetricWarning(warnings,"Revenue",revenueMetric);addMetricWarning(warnings,"Operating Expenses",expenseMetric);addMetricWarning(warnings,"Operating Profit",profitMetric);
        if(resolution.reason()!=null)warnings.add(resolution.reason());
        if(profitMetric.completeness()!=DataCompleteness.COMPLETE)warnings.add("Financial Plan Achievement is unavailable until actual Operating Profit is complete.");
        boolean comparable=revenueMetric.completeness()==DataCompleteness.COMPLETE
                &&expenseMetric.completeness()==DataCompleteness.COMPLETE&&profitMetric.completeness()==DataCompleteness.COMPLETE;
        return new FinancialAnalyticsResponse(exhibition.getId(),exhibition.getCode(),exhibition.getName(),
                Boolean.TRUE.equals(exhibition.getFinancialDataSynthetic()),start,end,java.time.temporal.ChronoUnit.DAYS.between(start,end)+1,periodType,
                revenueMetric,expenseMetric,profitMetric,plan,achievement,revenuePlan,expensePlan,profitPlan,
                new DeviationAnalysis(revenuePlan,expensePlan,profitPlan),comparable,warnings.stream().distinct().toList());
    }

    public ExhibitionComparisonResponse compare(ExhibitionComparisonRequest request){
        if(request==null||request.exhibitions()==null||request.exhibitions().isEmpty())throw new AnalyticsValidationException("exhibitions","Select at least one Exhibition for comparison");
        Set<Long> ids=new LinkedHashSet<>();
        for(ExhibitionPeriodRequest item:request.exhibitions()){
            if(item==null||item.exhibitionId()==null)throw new AnalyticsValidationException("exhibitions","Every comparison entry requires an Exhibition ID");
            if(!ids.add(item.exhibitionId()))throw new AnalyticsValidationException("exhibitions","An Exhibition may appear only once in a comparison");
            validatePeriod(item.periodStart(),item.periodEnd());
            if(item.periodType()==null||!PERIOD_TYPES.contains(item.periodType()))throw new AnalyticsValidationException("periodType","periodType must be MONTH, QUARTER, or FULL_EXHIBITION_PERIOD");
        }
        if(request.selectedPlanIds()!=null&&!ids.containsAll(request.selectedPlanIds().keySet()))throw new AnalyticsValidationException("selectedPlanIds","Selected plan IDs may be supplied only for selected Exhibitions");
        List<FinancialAnalyticsResponse> values=request.exhibitions().stream().map(item->analyze(item.exhibitionId(),item.periodStart(),item.periodEnd(),item.periodType(),request.selectedPlanIds()==null?null:request.selectedPlanIds().get(item.exhibitionId()))).toList();
        List<String> warnings=new ArrayList<>();
        boolean periodsComparable=request.exhibitions().stream().map(ExhibitionPeriodRequest::periodType).distinct().count()==1;
        boolean sameDates=request.exhibitions().stream().map(x->x.periodStart()+"/"+x.periodEnd()).distinct().count()==1;
        if(!periodsComparable)warnings.add("Selected Exhibitions use different period types; values are not fully comparable.");
        if(!sameDates)warnings.add("Selected Exhibitions use different reporting-period dates; values are not fully comparable.");
        boolean coverageComparable=coverageMatches(values);
        if(!coverageComparable)warnings.add("Financial data completeness differs across selected Exhibitions or is incomplete; values are not fully comparable.");
        values.forEach(v->v.warnings().forEach(w->warnings.add(v.exhibitionCode()+": "+w)));
        CombinedMetric combinedActual=combinedActual(values);
        CombinedMetric combinedAchievement=combinedAchievement(values);
        CombinedMetric combinedVariance=combinedVariance(values);
        boolean comparable=periodsComparable&&sameDates&&coverageComparable;
        boolean synthetic=values.stream().allMatch(FinancialAnalyticsResponse::financialDataSynthetic);
        return new ExhibitionComparisonResponse(values,combinedActual,combinedAchievement,combinedVariance,comparable,
                warnings.stream().distinct().toList(),synthetic);
    }

    private KpiMetric revenueMetric(RevenuePeriodSummary s){
        DataCompleteness state=s.incomplete()?DataCompleteness.INCOMPLETE:s.confirmedRevenue()==null?DataCompleteness.INSUFFICIENT_DATA:DataCompleteness.COMPLETE;
        String message=state==DataCompleteness.COMPLETE?null:state==DataCompleteness.INCOMPLETE?"Pending or period-spanning Revenue may change this value.":"No Revenue data exists for this Exhibition and period.";
        return new KpiMetric(s.confirmedRevenue(),s.pendingRevenue(),null,state,message);
    }
    private KpiMetric expenseMetric(ExpensePeriodSummary s){
        DataCompleteness state=s.incomplete()?DataCompleteness.INCOMPLETE:s.confirmedExpenses()==null?DataCompleteness.INSUFFICIENT_DATA:DataCompleteness.COMPLETE;
        String message=state==DataCompleteness.COMPLETE?null:state==DataCompleteness.INCOMPLETE?"Pending confirmation, allocation, or period-spanning expenses may change this value.":"No Operating Expenses data exists for this Exhibition and period.";
        return new KpiMetric(s.confirmedExpenses(),s.pendingConfirmationExpenses(),s.pendingAllocationExpenses(),state,message);
    }
    private KpiMetric operatingProfit(KpiMetric revenue,KpiMetric expenses){
        if(revenue.completeness()==DataCompleteness.COMPLETE&&expenses.completeness()==DataCompleteness.COMPLETE)
            return new KpiMetric(revenue.value().subtract(expenses.value()),null,null,DataCompleteness.COMPLETE,null);
        boolean unresolved=revenue.completeness()==DataCompleteness.INCOMPLETE||expenses.completeness()==DataCompleteness.INCOMPLETE;
        return new KpiMetric(null,null,null,unresolved?DataCompleteness.INCOMPLETE:DataCompleteness.INSUFFICIENT_DATA,
                unresolved?"Operating Profit is not final because Revenue or Operating Expenses is incomplete.":"Operating Profit is unavailable because required Revenue or Operating Expenses data is insufficient.");
    }
    private FinancialPlanAchievement achievement(FinancialPlanResolution r,KpiMetric actual){
        List<FinancialPlanResponse> candidates=r.matchingApprovedPlans();
        if(r.resolution().equals("AMBIGUOUS"))return new FinancialPlanAchievement("AMBIGUOUS",null,null,actual.value(),null,candidates,r.periodMismatchedApprovedPlans(),null,r.reason());
        if(r.selectedPlan()==null){String state=r.resolution().equals("PERIOD_MISMATCH")?"PERIOD_MISMATCH":"NO_DATA";return new FinancialPlanAchievement(state,null,null,actual.value(),null,candidates,r.periodMismatchedApprovedPlans(),null,r.reason());}
        BigDecimal planned=r.selectedPlan().plannedOperatingProfit();
        if(actual.completeness()!=DataCompleteness.COMPLETE)return new FinancialPlanAchievement("ACTUAL_INCOMPLETE",null,null,actual.value(),planned,candidates,r.periodMismatchedApprovedPlans(),r.selectedPlan().id(),"Actual Operating Profit is incomplete or insufficient.");
        if(planned.signum()>0)return new FinancialPlanAchievement("PERCENTAGE",actual.value().divide(planned,KPI_MATH).multiply(BigDecimal.valueOf(100)),null,actual.value(),planned,candidates,r.periodMismatchedApprovedPlans(),r.selectedPlan().id(),null);
        return new FinancialPlanAchievement("ABSOLUTE_VARIANCE",null,actual.value().subtract(planned),actual.value(),planned,candidates,r.periodMismatchedApprovedPlans(),r.selectedPlan().id(),"Planned Operating Profit is zero or negative; percentage achievement is not calculated.");
    }
    private PlanActualMeasure plannedActual(BigDecimal actual,BigDecimal planned,String measure,FinancialPlanResolution resolution){
        if(resolution.selectedPlan()==null)return new PlanActualMeasure(actual,null,null,null,resolution.resolution(),null,resolution.reason());
        if(actual==null)return new PlanActualMeasure(null,planned,null,null,"ACTUAL_INCOMPLETE","UNKNOWN","Actual data is unavailable or incomplete.");
        BigDecimal variance=switch(measure){case "REVENUE"->actual.subtract(planned);case "OPEX"->planned.subtract(actual);default->actual.subtract(planned);};
        BigDecimal percent=planned.signum()>0?variance.divide(planned,KPI_MATH).multiply(BigDecimal.valueOf(100)):null;
        String direction=variance.signum()>0?"FAVORABLE":variance.signum()<0?"UNFAVORABLE":"ON_PLAN";
        String status=planned.signum()>0?"AVAILABLE":"ABSOLUTE_VARIANCE_ONLY";
        return new PlanActualMeasure(actual,planned,variance,percent,status,direction,null);
    }
    private CombinedMetric combinedActual(List<FinancialAnalyticsResponse> values){
        BigDecimal sum=BigDecimal.ZERO;boolean any=false,complete=true;Map<Long,DataCompleteness> states=new LinkedHashMap<>();List<Long> included=new ArrayList<>();List<ComparisonExclusion> excluded=new ArrayList<>();
        for(FinancialAnalyticsResponse v:values){KpiMetric metric=v.operatingProfit();states.put(v.exhibitionId(),metric.completeness());if(metric.value()!=null){sum=sum.add(metric.value());any=true;included.add(v.exhibitionId());}else{complete=false;excluded.add(new ComparisonExclusion(v.exhibitionId(),v.exhibitionCode(),"Actual Operating Profit is "+metric.completeness()+"."));}}
        return new CombinedMetric(any?sum:null,complete,any?(complete?"CALCULATED":"PARTIAL") :"NO_DATA",included,excluded,states,
                complete?null:any?"Subtotal includes only Exhibitions with determinable actual Operating Profit; unavailable values were not treated as zero.":"No selected Exhibition has determinable actual Operating Profit.");
    }
    private CombinedMetric combinedAchievement(List<FinancialAnalyticsResponse> values){
        Map<Long,DataCompleteness> states=new LinkedHashMap<>();List<Long> included=new ArrayList<>();List<ComparisonExclusion> excluded=new ArrayList<>();
        boolean ambiguous=values.stream().anyMatch(v->"AMBIGUOUS".equals(v.financialPlanAchievement().status()));
        if(ambiguous){for(FinancialAnalyticsResponse v:values){states.put(v.exhibitionId(),v.operatingProfit().completeness());if("AMBIGUOUS".equals(v.financialPlanAchievement().status()))excluded.add(new ComparisonExclusion(v.exhibitionId(),v.exhibitionCode(),"Multiple Approved plans match; select one for this analysis."));}
            return new CombinedMetric(null,false,"AMBIGUOUS",List.of(),excluded,states,"Combined Financial Plan Achievement is withheld until every applicable Approved-plan ambiguity is explicitly resolved.");}
        BigDecimal actualSum=BigDecimal.ZERO,plannedSum=BigDecimal.ZERO;boolean any=false;
        for(FinancialAnalyticsResponse v:values){states.put(v.exhibitionId(),v.operatingProfit().completeness());FinancialPlanResponse plan=v.approvedPlan();
            if(plan==null){excluded.add(new ComparisonExclusion(v.exhibitionId(),v.exhibitionCode(),v.financialPlanAchievement().status().equals("PERIOD_MISMATCH")?"No Approved plan matches both reporting-period boundaries.":"No suitable Approved plan exists."));continue;}
            if(plan.plannedOperatingProfit().signum()<=0){excluded.add(new ComparisonExclusion(v.exhibitionId(),v.exhibitionCode(),"Approved Planned Operating Profit is zero or negative."));continue;}
            if(v.operatingProfit().completeness()!=DataCompleteness.COMPLETE){excluded.add(new ComparisonExclusion(v.exhibitionId(),v.exhibitionCode(),"Actual Operating Profit is "+v.operatingProfit().completeness()+"."));continue;}
            actualSum=actualSum.add(v.operatingProfit().value());plannedSum=plannedSum.add(plan.plannedOperatingProfit());included.add(v.exhibitionId());any=true;
        }
        if(!any)return new CombinedMetric(null,false,"NO_DATA",included,excluded,states,"No selected Exhibition meets the Approved-plan and actual-data eligibility rules.");
        return new CombinedMetric(actualSum.divide(plannedSum,KPI_MATH).multiply(BigDecimal.valueOf(100)),true,"CALCULATED",included,excluded,states,null);
    }
    private CombinedMetric combinedVariance(List<FinancialAnalyticsResponse> values){
        BigDecimal actual=BigDecimal.ZERO,planned=BigDecimal.ZERO;boolean any=false;Map<Long,DataCompleteness> states=new LinkedHashMap<>();List<Long> included=new ArrayList<>();List<ComparisonExclusion> excluded=new ArrayList<>();
        for(FinancialAnalyticsResponse v:values){states.put(v.exhibitionId(),v.operatingProfit().completeness());FinancialPlanResponse p=v.approvedPlan();if(p==null){String reason="AMBIGUOUS".equals(v.financialPlanAchievement().status())?"Multiple Approved plans match and none was selected.":v.financialPlanAchievement().status().equals("PERIOD_MISMATCH")?"No Approved plan matches both reporting-period boundaries.":"No matching Approved plan.";excluded.add(new ComparisonExclusion(v.exhibitionId(),v.exhibitionCode(),reason));continue;}if(p.plannedOperatingProfit().signum()<=0){excluded.add(new ComparisonExclusion(v.exhibitionId(),v.exhibitionCode(),"Approved Planned Operating Profit is zero or negative."));continue;}if(v.operatingProfit().completeness()!=DataCompleteness.COMPLETE){excluded.add(new ComparisonExclusion(v.exhibitionId(),v.exhibitionCode(),"Actual Operating Profit is "+v.operatingProfit().completeness()+"."));continue;}actual=actual.add(v.operatingProfit().value());planned=planned.add(p.plannedOperatingProfit());included.add(v.exhibitionId());any=true;}
        return new CombinedMetric(any?actual.subtract(planned):null,any,any?"CALCULATED":"NO_DATA",included,excluded,states,any?null:"No eligible Exhibition has determinable actual Operating Profit and a positive Approved plan.");
    }
    private boolean coverageMatches(List<FinancialAnalyticsResponse> values){
        for(java.util.function.Function<FinancialAnalyticsResponse,KpiMetric> f:List.<java.util.function.Function<FinancialAnalyticsResponse,KpiMetric>>of(FinancialAnalyticsResponse::revenue,FinancialAnalyticsResponse::operatingExpenses,FinancialAnalyticsResponse::operatingProfit)){
            if(values.stream().map(v->f.apply(v).completeness()).distinct().count()>1)return false;
            if(values.stream().anyMatch(v->f.apply(v).completeness()!=DataCompleteness.COMPLETE))return false;
        }
        return values.stream().map(v->v.financialPlanAchievement().status()).distinct().count()==1;
    }
    private void addMetricWarning(List<String> warnings,String name,KpiMetric metric){if(metric.message()!=null)warnings.add(name+": "+metric.message());}
    private Exhibition requireExhibition(Long id){return exhibitions.findById(id).filter(e->SupportedExhibitions.containsCode(e.getCode())).orElseThrow(()->new ExhibitionNotFoundException(id));}
    private void validatePeriod(LocalDate start,LocalDate end){if(start==null||end==null)throw new AnalyticsValidationException("period","periodStart and periodEnd are required");if(end.isBefore(start))throw new AnalyticsValidationException("periodEnd","periodEnd cannot precede periodStart");}
}
