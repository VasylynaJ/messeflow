package com.messeflow.messeflowapi.financialplan.service;

import com.messeflow.messeflowapi.exhibition.catalogue.SupportedExhibitions;
import com.messeflow.messeflowapi.exhibition.entity.Exhibition;
import com.messeflow.messeflowapi.exhibition.repository.ExhibitionRepository;
import com.messeflow.messeflowapi.exhibition.service.ExhibitionNotFoundException;
import com.messeflow.messeflowapi.financialplan.dto.*;
import com.messeflow.messeflowapi.financialplan.entity.*;
import com.messeflow.messeflowapi.financialplan.repository.FinancialPlanRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

@Service
@Transactional(readOnly=true)
public class FinancialPlanService {
    private final FinancialPlanRepository plans;
    private final ExhibitionRepository exhibitions;
    public FinancialPlanService(FinancialPlanRepository plans,ExhibitionRepository exhibitions){this.plans=plans;this.exhibitions=exhibitions;}

    public List<FinancialPlanResponse> findByExhibition(Long exhibitionId){
        requireExhibition(exhibitionId);
        return plans.findAllByExhibition_IdOrderById(exhibitionId).stream().map(FinancialPlanResponse::from).toList();
    }
    public FinancialPlanResponse findById(Long id){
        return plans.findById(id).map(FinancialPlanResponse::from).orElseThrow(()->new FinancialPlanNotFoundException(id));
    }

    /** Future controlled import hook. Plans are always created as Draft; workbook status cannot approve them. */
    @Transactional
    public FinancialPlanResponse recordImportedDraft(FinancialPlanImportCommand command){
        if(command==null)throw new FinancialPlanValidationException("request","Financial Plan data is required");
        String code=trim(command.exhibitionCode());
        if(!SupportedExhibitions.containsCode(code))throw new FinancialPlanValidationException("exhibitionCode","Unknown Exhibition code");
        Exhibition exhibition=exhibitions.findByCode(code).orElseThrow(()->new FinancialPlanValidationException("exhibitionCode","Unknown Exhibition code"));
        String planId=trim(command.planId());
        if(planId==null||planId.isEmpty())throw new FinancialPlanValidationException("planId","Plan ID is required");
        if(planId.length()>50)throw new FinancialPlanValidationException("planId","Plan ID must not exceed 50 characters");
        BigDecimal revenue=validateAmount(command.plannedRevenue(),"plannedRevenue");
        BigDecimal expensesAmount=validateAmount(command.plannedOperatingExpenses(),"plannedOperatingExpenses");
        if(command.planPeriodStart()==null)throw new FinancialPlanValidationException("planPeriodStart","Plan Period Start is required");
        if(command.planPeriodEnd()==null)throw new FinancialPlanValidationException("planPeriodEnd","Plan Period End is required");
        if(command.planPeriodEnd().isBefore(command.planPeriodStart()))throw new FinancialPlanValidationException("planPeriodEnd","Plan Period End cannot precede Plan Period Start");
        if(plans.findByExhibition_IdAndPlanId(exhibition.getId(),planId).isPresent())throw new FinancialPlanConflictException("Plan ID already exists for this Exhibition; existing plans are not overwritten");
        FinancialPlan plan=new FinancialPlan(exhibition,planId,revenue,expensesAmount,command.planPeriodStart(),command.planPeriodEnd(),Instant.now());
        return FinancialPlanResponse.from(plans.save(plan));
    }

    /** Draft-to-Approved transition exposed by the workflow API; role checks are deferred. */
    @Transactional
    public FinancialPlanResponse approve(Long planDatabaseId){
        FinancialPlan plan=plans.findById(planDatabaseId).orElseThrow(()->new FinancialPlanNotFoundException(planDatabaseId));
        if(plan.getStatus()!=FinancialPlanStatus.DRAFT)throw new FinancialPlanConflictException("Only a Draft Financial Plan can be approved");
        plan.approve(); return FinancialPlanResponse.from(plan);
    }

    /** Exact-period resolution. Multiple approved candidates require an explicit per-analysis plan ID. */
    public FinancialPlanResolution resolve(Long exhibitionId,LocalDate start,LocalDate end,Long selectedPlanId){
        requireExhibition(exhibitionId);
        if(start==null||end==null||end.isBefore(start))throw new FinancialPlanValidationException("period","periodStart and periodEnd are required and periodEnd must not precede periodStart");
        List<FinancialPlan> approved=plans.findAllByExhibition_IdAndStatusOrderById(exhibitionId,FinancialPlanStatus.APPROVED);
        List<FinancialPlan> matching=approved.stream().filter(p->p.getPlanPeriodStart().equals(start)&&p.getPlanPeriodEnd().equals(end)).toList();
        List<FinancialPlan> mismatched=approved.stream().filter(p->!p.getPlanPeriodStart().equals(start)||!p.getPlanPeriodEnd().equals(end)).toList();
        List<FinancialPlanResponse> matchingResponses=matching.stream().map(FinancialPlanResponse::from).toList();
        List<FinancialPlanResponse> mismatchedResponses=mismatched.stream().map(FinancialPlanResponse::from).toList();
        if(matching.isEmpty()){
            if(selectedPlanId!=null)throw new FinancialPlanValidationException("selectedPlanId","Selected Plan ID is not an Approved plan matching the requested period");
            boolean periodMismatch=!approved.isEmpty();
            return new FinancialPlanResolution(exhibitionId,start,end,periodMismatch?"PERIOD_MISMATCH":"NO_DATA",matchingResponses,mismatchedResponses,null,true,
                    periodMismatch?"Approved plans exist, but none match both period boundaries":"No Approved Financial Plan exists for this Exhibition");
        }
        if(selectedPlanId!=null&&matching.stream().noneMatch(p->p.getId().equals(selectedPlanId)))
            throw new FinancialPlanValidationException("selectedPlanId","Selected Plan ID is not an Approved plan matching the requested period");
        if(matching.size()==1){
            FinancialPlanResponse selected=matchingResponses.get(0);
            return new FinancialPlanResolution(exhibitionId,start,end,selectedPlanId==null?"UNIQUE":"SELECTED",matchingResponses,mismatchedResponses,selected,false,null);
        }
        if(selectedPlanId==null)return new FinancialPlanResolution(exhibitionId,start,end,"AMBIGUOUS",matchingResponses,mismatchedResponses,null,true,"Select one of the matching Approved plans for this analysis");
        FinancialPlanResponse selected=matching.stream().filter(p->p.getId().equals(selectedPlanId)).findFirst().map(FinancialPlanResponse::from).orElseThrow();
        return new FinancialPlanResolution(exhibitionId,start,end,"SELECTED",matchingResponses,mismatchedResponses,selected,false,null);
    }

    private Exhibition requireExhibition(Long id){return exhibitions.findById(id).filter(e->SupportedExhibitions.containsCode(e.getCode())).orElseThrow(()->new ExhibitionNotFoundException(id));}
    private static BigDecimal validateAmount(BigDecimal amount,String field){
        if(amount==null)throw new FinancialPlanValidationException(field,"Amount is required");
        if(amount.scale()>2)throw new FinancialPlanValidationException(field,"Amount may have at most two decimal places");
        if(amount.signum()<0)throw new FinancialPlanValidationException(field,"Amount must not be negative");
        return amount.setScale(2);
    }
    private static String trim(String value){return value==null?null:value.trim();}
}
