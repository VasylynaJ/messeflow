package com.messeflow.messeflowapi;

import com.messeflow.messeflowapi.expense.entity.AllocationDriver;
import com.messeflow.messeflowapi.expense.entity.ExpenseStatus;
import com.messeflow.messeflowapi.expense.service.*;
import com.messeflow.messeflowapi.exhibition.repository.ExhibitionRepository;
import com.messeflow.messeflowapi.financialplan.entity.FinancialPlanStatus;
import com.messeflow.messeflowapi.financialplan.repository.FinancialPlanRepository;
import com.messeflow.messeflowapi.financialplan.service.*;
import com.messeflow.messeflowapi.imports.entity.ImportBatchStatus;
import com.messeflow.messeflowapi.imports.entity.ImportRowType;
import com.messeflow.messeflowapi.imports.repository.ImportBatchRepository;
import com.messeflow.messeflowapi.imports.repository.ImportRowRepository;
import com.messeflow.messeflowapi.revenue.entity.RevenueStatus;
import com.messeflow.messeflowapi.revenue.repository.RevenueRepository;
import com.messeflow.messeflowapi.revenue.service.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Date;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest @AutoConfigureMockMvc @Transactional
class WorkflowApiIntegrationTest {
    private static final LocalDate START=LocalDate.parse("2027-01-01");
    private static final LocalDate END=LocalDate.parse("2027-12-31");
    @Autowired MockMvc mvc;
    @Autowired ExhibitionRepository exhibitions;
    @Autowired RevenueService revenue;
    @Autowired RevenueRepository revenueRows;
    @Autowired OperatingExpenseService expenses;
    @Autowired FinancialPlanService plans;
    @Autowired FinancialPlanRepository planRows;
    @Autowired ImportBatchRepository batches;
    @Autowired ImportRowRepository importRows;

    @Test void revenueConfirmationTransitionsOnceAndAnalyticsReflectsIt() throws Exception {
        String suffix=UUID.randomUUID().toString();
        var pending=revenue.recordImported(new RevenueImportCommand("ITB-2027","WF-R-"+suffix,"Standard","Sponsorship","Sponsorship",new BigDecimal("125.50"),START,END,null,null,null,null,null,null,null),RevenueStatus.PENDING_CONFIRMATION);
        mvc.perform(post("/api/revenue/{id}/confirm",pending.id()).contentType("application/json").content("{\"evidenceReferenceOrDescription\":\"invoice INV-42\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CONFIRMED_ELIGIBLE"));
        mvc.perform(post("/api/revenue/{id}/confirm",pending.id()).contentType("application/json").content("{\"evidenceReferenceOrDescription\":\"again\"}"))
                .andExpect(status().isConflict());
        mvc.perform(get("/api/exhibitions/{id}/analytics",id("ITB-2027")).queryParam("periodStart",START.toString()).queryParam("periodEnd",END.toString()).queryParam("periodType","FULL_EXHIBITION_PERIOD"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.revenue.value").value(125.50)).andExpect(jsonPath("$.revenue.completeness").value("COMPLETE"));
        mvc.perform(post("/api/revenue/{id}/confirm",Long.MAX_VALUE).contentType("application/json").content("{\"evidenceReferenceOrDescription\":\"evidence\"}"))
                .andExpect(status().isNotFound());
        mvc.perform(post("/api/revenue/{id}/confirm",pending.id()).contentType("application/json").content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test void closedPeriodRevenueAdjustmentUsesItsDedicatedReviewTransition() throws Exception {
        String suffix=UUID.randomUUID().toString();
        var original=revenue.recordImported(new RevenueImportCommand("ITB-2027","WF-ORIG-"+suffix,"Standard","Original","Sponsorship",new BigDecimal("100.00"),START,END,null,null,null,null,null,null,null),RevenueStatus.CONFIRMED_ELIGIBLE);
        var adjustment=revenue.recordImported(new RevenueImportCommand("ITB-2027","WF-REF-"+suffix,"Refund","Refund","Sponsorship",new BigDecimal("-10.00"),START,END,null,null,null,original.transactionId(),"Refund reason",null,null),RevenueStatus.PENDING_CLOSED_PERIOD_REVIEW);
        mvc.perform(post("/api/revenue/{id}/confirm",adjustment.id()).contentType("application/json").content("{\"evidenceReferenceOrDescription\":\"credit note\"}"))
                .andExpect(status().isConflict());
        mvc.perform(post("/api/revenue/{id}/confirm-closed-period-adjustment",adjustment.id()).contentType("application/json").content("{\"evidenceReferenceOrDescription\":\"credit note\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CONFIRMED_ELIGIBLE"));
    }

    @Test void expenseConfirmationIsSingleUseAndPendingAllocationRemainsOutOfKpi() throws Exception {
        String suffix=UUID.randomUUID().toString();
        var pending=expenses.recordImported(new ExpenseImportCommand("ITB-2027","WF-E-"+suffix,"Standard","Venue","Venue & Facilities",new BigDecimal("100.00"),START,END,null,null,null,null,null,null,null),ExpenseStatus.PENDING_CONFIRMATION);
        mvc.perform(post("/api/expenses/{id}/confirm",pending.id()).contentType("application/json").content("{\"evidenceReferenceOrDescription\":\"invoice INV-55\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CONFIRMED_ELIGIBLE"));
        mvc.perform(post("/api/expenses/{id}/confirm",pending.id()).contentType("application/json").content("{\"evidenceReferenceOrDescription\":\"again\"}"))
                .andExpect(status().isConflict());
        long itb=id("ITB-2027"), demo=id("DEMO-A");
        String body="{\"driver\":\"EXHIBITION_AREA\",\"portions\":[{\"exhibitionId\":"+itb+",\"driverValue\":1},{\"exhibitionId\":"+demo+",\"driverValue\":1}]}";
        String proposal=mvc.perform(post("/api/expenses/{id}/allocations",pending.id()).contentType("application/json").content(body))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("PROPOSED")).andExpect(jsonPath("$.revision").value(1)).andReturn().getResponse().getContentAsString();
        long allocationId=number(proposal,"id");
        mvc.perform(get("/api/exhibitions/{id}/analytics",itb).queryParam("periodStart",START.toString()).queryParam("periodEnd",END.toString()).queryParam("periodType","FULL_EXHIBITION_PERIOD"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.operatingExpenses.value").value(nullValue())).andExpect(jsonPath("$.operatingExpenses.pendingAllocationValue").value(50.0)).andExpect(jsonPath("$.operatingProfit.value").value(nullValue()));
        mvc.perform(post("/api/expense-allocations/{id}/reject",allocationId)).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("REJECTED"));
        String revision=mvc.perform(post("/api/expenses/{id}/allocations",pending.id()).contentType("application/json").content(body))
                .andExpect(status().isOk()).andExpect(jsonPath("$.revision").value(2)).andReturn().getResponse().getContentAsString();
        long nextId=number(revision,"id");
        mvc.perform(post("/api/expense-allocations/{id}/confirm",nextId)).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CONFIRMED"));
        mvc.perform(post("/api/expense-allocations/{id}/confirm",nextId)).andExpect(status().isConflict());
        mvc.perform(get("/api/expenses/{id}/allocations",pending.id())).andExpect(status().isOk()).andExpect(jsonPath("$[0].revision").value(1)).andExpect(jsonPath("$[1].revision").value(2));
        mvc.perform(get("/api/exhibitions/{id}/analytics",itb).queryParam("periodStart",START.toString()).queryParam("periodEnd",END.toString()).queryParam("periodType","FULL_EXHIBITION_PERIOD"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.operatingExpenses.value").value(50.0)).andExpect(jsonPath("$.operatingExpenses.pendingAllocationValue").doesNotExist());
    }

    @Test void allocationWithMissingDriverValuesStaysPendingAndCannotBeApproved() throws Exception {
        String suffix=UUID.randomUUID().toString();
        var source=expenses.recordImported(new ExpenseImportCommand("ITB-2027","WF-MISS-"+suffix,"Standard","Shared","Venue & Facilities",new BigDecimal("30.00"),START,END,null,null,null,null,null,null,null),ExpenseStatus.CONFIRMED_ELIGIBLE);
        String body="{\"driver\":\"ACTUAL_USAGE\",\"portions\":[{\"exhibitionId\":"+id("ITB-2027")+",\"driverValue\":null},{\"exhibitionId\":"+id("DEMO-B")+",\"driverValue\":0}]}";
        String response=mvc.perform(post("/api/expenses/{id}/allocations",source.id()).contentType("application/json").content(body))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("PENDING_ALLOCATION")).andReturn().getResponse().getContentAsString();
        mvc.perform(post("/api/expense-allocations/{id}/confirm",number(response,"id"))).andExpect(status().isConflict());
    }

    @Test void draftPlanCanBeApprovedOnceAndOnlyThenCanResolve() throws Exception {
        String suffix=UUID.randomUUID().toString();
        var draft=plans.recordImportedDraft(new FinancialPlanImportCommand("ITB-2027","WF-P-"+suffix,new BigDecimal("500.00"),new BigDecimal("200.00"),START,END));
        assertEquals(FinancialPlanStatus.DRAFT,planRows.findById(draft.id()).orElseThrow().getStatus());
        mvc.perform(post("/api/financial-plans/{id}/approve",draft.id())).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("Approved"));
        mvc.perform(post("/api/financial-plans/{id}/approve",draft.id())).andExpect(status().isConflict());
        mvc.perform(post("/api/financial-plans/{id}/approve",Long.MAX_VALUE)).andExpect(status().isNotFound());
        assertEquals("UNIQUE",plans.resolve(id("ITB-2027"),START,END,null).resolution());
    }

    @Test void importBatchConfirmationDoesNotConfirmItsRevenueRecordAndCorrectionAcceptsPreviewDateFormat() throws Exception {
        String suffix=UUID.randomUUID().toString();
        byte[] book=workbook(suffix);
        String response=mvc.perform(multipart("/api/imports").file(new MockMultipartFile("file","flow.xlsx","application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",book)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("PREVIEW_READY")).andReturn().getResponse().getContentAsString();
        long batchId=number(response,"id");
        var row=importRows.findAllByBatch_IdOrderBySourceRowNumber(batchId).stream().filter(r->r.getType()==ImportRowType.REVENUE).findFirst().orElseThrow();
        mvc.perform(patch("/api/imports/{batch}/rows/{row}",batchId,row.getId()).contentType("application/json")
                        .content("{\"Amount\":10,\"Service Start Date\":\"01.01.2027\",\"Service End Date\":\"31.12.2027\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("VALID"));
        mvc.perform(post("/api/imports/{id}/confirm",batchId).contentType("application/json").content("{\"selectedRowIds\":["+row.getId()+"]}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CONFIRMED"));
        var stored=revenueRows.findByExhibition_IdAndTransactionIdKey(id("ITB-2027"),"import-"+suffix.toLowerCase()).orElseThrow();
        assertEquals(RevenueStatus.PENDING_CONFIRMATION,stored.getStatus());
        mvc.perform(post("/api/revenue/{id}/confirm",stored.getId()).contentType("application/json").content("{\"evidenceReferenceOrDescription\":\"support\"}"))
                .andExpect(status().isOk());
        assertEquals(ImportBatchStatus.CONFIRMED,batches.findById(batchId).orElseThrow().getStatus());
    }

    private long id(String code){return exhibitions.findByCode(code).orElseThrow().getId();}
    private static long number(String json,String property){return Long.parseLong(json.replaceAll(".*\\\""+property+"\\\":([0-9]+).*","$1"));}
    private static byte[] workbook(String suffix)throws Exception {
        try(XSSFWorkbook book=new XSSFWorkbook();ByteArrayOutputStream out=new ByteArrayOutputStream()){
            var exhibition=book.createSheet("Exhibition");var eh=exhibition.createRow(0);eh.createCell(0).setCellValue("Exhibition ID");eh.createCell(1).setCellValue("Exhibition Name");var er=exhibition.createRow(1);er.createCell(0).setCellValue("ITB-2027");er.createCell(1).setCellValue("ITB Berlin");
            String[] headers={"Transaction ID","Transaction Type","Description","Category","Amount","Service Start Date","Service End Date","Customer","Partner","Supplier","Original Transaction ID","Correction Reason","Other Explanation"};
            var revenue=book.createSheet("Revenue");var rh=revenue.createRow(0);for(int i=0;i<headers.length;i++)rh.createCell(i).setCellValue(headers[i]);var rr=revenue.createRow(1);rr.createCell(0).setCellValue("IMPORT-"+suffix);rr.createCell(1).setCellValue("Standard");rr.createCell(2).setCellValue("Imported demo");rr.createCell(3).setCellValue("Sponsorship");rr.createCell(4).setCellValue(0);rr.createCell(5).setCellValue(Date.from(START.atStartOfDay(java.time.ZoneId.systemDefault()).toInstant()));rr.createCell(6).setCellValue(Date.from(END.atStartOfDay(java.time.ZoneId.systemDefault()).toInstant()));
            String[] expenseHeaders=headers.clone();var expense=book.createSheet("Operating Expenses");var xh=expense.createRow(0);for(int i=0;i<expenseHeaders.length;i++)xh.createCell(i).setCellValue(expenseHeaders[i]);
            var plan=book.createSheet("Financial Plan");String[] planHeaders={"Plan ID","Planned Revenue","Planned Operating Expenses","Plan Period Start","Plan Period End"};var ph=plan.createRow(0);for(int i=0;i<planHeaders.length;i++)ph.createCell(i).setCellValue(planHeaders[i]);book.write(out);return out.toByteArray();
        }
    }
}
