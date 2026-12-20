package com.messeflow.messeflowapi.imports;

import com.messeflow.messeflowapi.expense.entity.ExpenseStatus;
import com.messeflow.messeflowapi.expense.repository.OperatingExpenseRepository;
import com.messeflow.messeflowapi.expense.service.*;
import com.messeflow.messeflowapi.expense.entity.AllocationDriver;
import com.messeflow.messeflowapi.imports.entity.ImportRowStatus;
import com.messeflow.messeflowapi.imports.entity.ImportRowType;
import com.messeflow.messeflowapi.imports.repository.ImportBatchRepository;
import com.messeflow.messeflowapi.imports.repository.ImportRowRepository;
import com.messeflow.messeflowapi.revenue.entity.RevenueStatus;
import com.messeflow.messeflowapi.revenue.repository.RevenueRepository;
import com.messeflow.messeflowapi.revenue.service.*;
import com.messeflow.messeflowapi.financialplan.entity.FinancialPlanStatus;
import com.messeflow.messeflowapi.financialplan.repository.FinancialPlanRepository;
import com.messeflow.messeflowapi.exhibition.repository.ExhibitionRepository;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;
import java.io.ByteArrayOutputStream;
import java.time.LocalDate;
import java.util.Date;
import java.util.List;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest @AutoConfigureMockMvc @Transactional
class ImportControllerTest {
    @Autowired MockMvc mvc;
    @Autowired ImportRowRepository rows;
    @Autowired ImportBatchRepository batches;
    @Autowired RevenueRepository revenueRows;
    @Autowired OperatingExpenseRepository expenseRows;
    @Autowired FinancialPlanRepository plans;
    @Autowired ExhibitionRepository exhibitions;
    @Autowired RevenueService revenue;
    @Autowired OperatingExpenseService expenses;

    @Test void importsRevenueAndOrdinaryExpenseAsPendingAndKeepsTheirKpiValuesVisible() throws Exception {
        String suffix=UUID.randomUUID().toString();
        long revenueBatch=upload(workbook(new Object[][]{revenueRow("REV-"+suffix,"Standard","Sponsorship",125.50,"2027-01-02","2027-01-02",null,null)},new Object[0][],new Object[0][]));
        long expenseBatch=upload(workbook(new Object[0][],new Object[][]{expenseRow("OPEX-"+suffix,"Standard","Venue & Facilities",40.25,"2027-01-02","2027-01-02",null,null)},new Object[0][]));
        long revenueRow=rowId(revenueBatch,ImportRowType.REVENUE), expenseRow=rowId(expenseBatch,ImportRowType.OPERATING_EXPENSE);
        confirm(revenueBatch,revenueRow);confirm(expenseBatch,expenseRow);
        var storedRevenue=revenueRows.findByExhibition_IdAndTransactionIdKey(exhibitionId(),"rev-"+suffix.toLowerCase()).orElseThrow();
        var storedExpense=expenseRows.findByExhibition_IdAndTransactionIdKey(exhibitionId(),"opex-"+suffix.toLowerCase()).orElseThrow();
        assertEquals(RevenueStatus.PENDING_CONFIRMATION,storedRevenue.getStatus());
        assertEquals(ExpenseStatus.PENDING_CONFIRMATION,storedExpense.getStatus());
        var rSummary=revenue.summarize(exhibitionId(),LocalDate.parse("2027-01-01"),LocalDate.parse("2027-12-31"));
        var eSummary=expenses.summarize(exhibitionId(),LocalDate.parse("2027-01-01"),LocalDate.parse("2027-12-31"));
        assertNull(rSummary.confirmedRevenue());assertEquals(125.50,rSummary.pendingRevenue().doubleValue());assertTrue(rSummary.incomplete());
        assertNull(eSummary.confirmedExpenses());assertEquals(40.25,eSummary.pendingConfirmationExpenses().doubleValue());assertTrue(eSummary.incomplete());
        revenue.confirm(storedRevenue.getId(),"invoice evidence");expenses.confirm(storedExpense.getId(),"invoice evidence");
        assertEquals(125.50,revenue.summarize(exhibitionId(),LocalDate.parse("2027-01-01"),LocalDate.parse("2027-12-31")).confirmedRevenue().doubleValue());
        assertEquals(40.25,expenses.summarize(exhibitionId(),LocalDate.parse("2027-01-01"),LocalDate.parse("2027-12-31")).confirmedExpenses().doubleValue());
    }

    @Test void importsPlansAsDraftAndDoesNotApproveThem() throws Exception {
        long batch=upload(workbook(new Object[0][],new Object[0][],new Object[][]{planRow("PLAN-"+UUID.randomUUID())}));
        confirm(batch,rowId(batch,ImportRowType.FINANCIAL_PLAN));
        var imported=plans.findAllByExhibition_IdOrderById(exhibitionId()).stream().filter(p->p.getPlanId().startsWith("PLAN-")).reduce((a,b)->b).orElseThrow();
        assertEquals(FinancialPlanStatus.DRAFT,imported.getStatus());
    }

    @Test void sharedExpenseWithoutDriverDataStaysPendingAndUnapprovedAllocationIsNotFinal() {
        String suffix=UUID.randomUUID().toString();
        var noDriver=expenses.recordImported(new ExpenseImportCommand("ITB-2027","SHARED-PENDING-"+suffix,"Standard","Shared venue","Venue & Facilities",new java.math.BigDecimal("80.00"),LocalDate.parse("2027-01-01"),LocalDate.parse("2027-12-31"),null,null,null,null,null,null,null),ExpenseStatus.PENDING_ALLOCATION);
        var missing=expenses.summarize(exhibitionId(),LocalDate.parse("2027-01-01"),LocalDate.parse("2027-12-31"));
        assertEquals(80.0,missing.pendingAllocationExpenses().doubleValue());assertTrue(missing.incomplete());
        Long demoId=exhibitions.findByCode("DEMO-A").orElseThrow().getId();
        var source=expenses.recordImported(new ExpenseImportCommand("ITB-2027","SHARED-REVIEW-"+suffix,"Standard","Shared power","Venue & Facilities",new java.math.BigDecimal("100.00"),LocalDate.parse("2027-01-01"),LocalDate.parse("2027-12-31"),null,null,null,null,null,null,null),ExpenseStatus.PENDING_CONFIRMATION);
        var proposal=expenses.proposeSharedAllocation(source.id(),AllocationDriver.EXHIBITION_AREA,List.of(new AllocationInput(exhibitionId(),new java.math.BigDecimal("1")),new AllocationInput(demoId,new java.math.BigDecimal("1"))));
        assertEquals("PROPOSED",proposal.status());
        var destination=expenses.summarize(demoId,LocalDate.parse("2027-01-01"),LocalDate.parse("2027-12-31"));
        assertEquals(50.0,destination.pendingAllocationExpenses().doubleValue());assertTrue(destination.incomplete());
    }

    @Test @Transactional(propagation=Propagation.NOT_SUPPORTED) void anyPersistenceFailureRollsBackEarlierRowsAndLeavesAFailedBatchRecord() throws Exception {
        String first="ATOMIC-"+UUID.randomUUID();String badOriginal="MISSING-"+UUID.randomUUID();
        long batch=upload(workbook(new Object[][]{
                revenueRow(first,"Standard","Sponsorship",20,"2027-01-01","2027-01-01",null,null),
                revenueRow("ADJ-"+UUID.randomUUID(),"Refund","Sponsorship",-5,"2027-01-01","2027-01-01",badOriginal,"required reason")
        },new Object[0][],new Object[0][]));
        var selected=rows.findAllByBatch_IdOrderBySourceRowNumber(batch);
        mvc.perform(post("/api/imports/{id}/confirm",batch).contentType("application/json")
                .content("{\"selectedRowIds\":["+selected.get(0).getId()+","+selected.get(1).getId()+"]}"))
                .andExpect(status().isConflict());
        assertTrue(revenueRows.findByExhibition_IdAndTransactionIdKey(exhibitionId(),first.toLowerCase()).isEmpty());
        assertEquals(com.messeflow.messeflowapi.imports.entity.ImportBatchStatus.FAILED,batches.findById(batch).orElseThrow().getStatus());
    }

    @Test void correctionIsRevalidatedDisallowedFieldsRejectedAndRowsCanBeExcluded() throws Exception {
        long batch=upload(workbook(new Object[][]{revenueRow("FIX-"+UUID.randomUUID(),"Standard","Sponsorship",0,"2027-01-01","2027-01-01",null,null),revenueRow("EXC-"+UUID.randomUUID(),"Standard","unknown",40,"2027-01-01","2027-01-01",null,null)},new Object[0][],new Object[0][]));
        var batchRows=rows.findAllByBatch_IdOrderBySourceRowNumber(batch);long fix=batchRows.get(0).getId(),exclude=batchRows.get(1).getId();
        mvc.perform(patch("/api/imports/{batch}/rows/{row}",batch,fix).contentType("application/json").content("{\"Transaction ID\":\"changed\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(patch("/api/imports/{batch}/rows/{row}",batch,fix).contentType("application/json").content("{\"Amount\":75.25}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("VALID"));
        mvc.perform(post("/api/imports/{batch}/rows/{row}/exclude",batch,exclude)).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("EXCLUDED"));
        confirm(batch,fix);
        assertNotNull(rows.findById(fix).orElseThrow().getPersistedRecordId());assertNull(rows.findById(exclude).orElseThrow().getPersistedRecordId());
    }

    @Test void repeatedIdenticalRowsBecomeDuplicateAndDifferentRowsBecomeConflict() throws Exception {
        String id="DUPE-"+UUID.randomUUID();
        long identical=upload(workbook(new Object[][]{revenueRow(id,"Standard","Sponsorship",10,"2027-01-01","2027-01-01",null,null),revenueRow(id,"Standard","Sponsorship",10,"2027-01-01","2027-01-01",null,null)},new Object[0][],new Object[0][]));
        var same=rows.findAllByBatch_IdOrderBySourceRowNumber(identical);assertEquals(ImportRowStatus.VALID,same.get(0).getStatus());assertEquals(ImportRowStatus.DUPLICATE,same.get(1).getStatus());
        long conflict=upload(workbook(new Object[][]{revenueRow(id+"C","Standard","Sponsorship",10,"2027-01-01","2027-01-01",null,null),revenueRow(id+"C","Standard","Sponsorship",11,"2027-01-01","2027-01-01",null,null)},new Object[0][],new Object[0][]));
        assertTrue(rows.findAllByBatch_IdOrderBySourceRowNumber(conflict).stream().allMatch(r->r.getStatus()==ImportRowStatus.CONFLICT));
        mvc.perform(post("/api/imports/{id}/confirm",conflict).contentType("application/json").content("{\"selectedRowIds\":["+rows.findAllByBatch_IdOrderBySourceRowNumber(conflict).get(0).getId()+"]}"))
                .andExpect(status().isConflict());
        confirm(identical,same.get(0).getId());
        assertNull(rows.findById(same.get(1).getId()).orElseThrow().getPersistedRecordId());
    }

    @Test void existingOperationsAreClassifiedAsDuplicateOrConflict() throws Exception {
        String id="EXIST-"+UUID.randomUUID();var exhibition=exhibitions.findByCode("ITB-2027").orElseThrow();
        revenue.recordImported(new RevenueImportCommand("ITB-2027",id,"Standard","Booth","Sponsorship",new java.math.BigDecimal("50.00"),LocalDate.parse("2027-01-01"),LocalDate.parse("2027-01-01"),null,null,null,null,null,null,null),RevenueStatus.PENDING_CONFIRMATION);
        long duplicate=upload(workbook(new Object[][]{revenueRow(id,"Standard","Sponsorship",50,"2027-01-01","2027-01-01",null,null,"Booth")},new Object[0][],new Object[0][]));
        assertEquals(ImportRowStatus.DUPLICATE,rows.findAllByBatch_IdOrderBySourceRowNumber(duplicate).get(0).getStatus());
        long conflict=upload(workbook(new Object[][]{revenueRow(id,"Standard","Sponsorship",50,"2027-01-01","2027-01-01",null,null,"Different")},new Object[0][],new Object[0][]));
        assertEquals(ImportRowStatus.CONFLICT,rows.findAllByBatch_IdOrderBySourceRowNumber(conflict).get(0).getStatus());
    }

    @Test void batchHistoryShowsOutcomeAndPersistedRecordLinkAfterConfirmation() throws Exception {
        long batch=upload(workbook(new Object[][]{revenueRow("HIST-"+UUID.randomUUID(),"Standard","Sponsorship",30,"2027-01-01","2027-01-01",null,null)},new Object[0][],new Object[0][]));
        long row=rowId(batch,ImportRowType.REVENUE);confirm(batch,row);
        mvc.perform(post("/api/imports/{id}/confirm",batch).contentType("application/json").content("{\"selectedRowIds\":["+row+"]}"))
                .andExpect(status().isConflict());
        mvc.perform(get("/api/imports/{id}",batch)).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CONFIRMED"));
        mvc.perform(get("/api/imports/{id}/preview",batch)).andExpect(status().isOk()).andExpect(jsonPath("$[0].persistedRecordId").isNumber());
    }

    @Test void persistsFileLevelValidationFailureForMissingSheet() throws Exception {
        MockMultipartFile file=new MockMultipartFile("file","bad.xlsx","application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",workbook(false));
        mvc.perform(multipart("/api/imports").file(file)).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("FAILED"))
                .andExpect(jsonPath("$.failureDetails").value(org.hamcrest.Matchers.containsString("exactly")));
    }

    @Test void recordsUnsupportedWorkbookAttemptInHistory() throws Exception {
        MockMultipartFile file=new MockMultipartFile("file","legacy.xls","application/vnd.ms-excel",new byte[]{1,2,3});
        mvc.perform(multipart("/api/imports").file(file)).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("FAILED"))
                .andExpect(jsonPath("$.failureDetails").value("Only .xlsx files are supported"));
    }

    private long upload(byte[] data)throws Exception{
        MockMultipartFile file=new MockMultipartFile("file","workbook.xlsx","application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",data);
        String response=mvc.perform(multipart("/api/imports").file(file)).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("PREVIEW_READY"))
                .andReturn().getResponse().getContentAsString();
        return Long.parseLong(response.replaceAll(".*\\\"id\\\":([0-9]+).*","$1"));
    }
    private void confirm(long batch,long row)throws Exception{mvc.perform(post("/api/imports/{id}/confirm",batch).contentType("application/json").content("{\"selectedRowIds\":["+row+"]}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CONFIRMED"));}
    private long rowId(long batch,ImportRowType type){return rows.findAllByBatch_IdOrderBySourceRowNumber(batch).stream().filter(r->r.getType()==type).findFirst().orElseThrow().getId();}
    private Long exhibitionId(){return exhibitions.findByCode("ITB-2027").orElseThrow().getId();}

    private byte[] workbook(boolean allSheets)throws Exception{return workbook(new Object[0][],new Object[0][],allSheets?new Object[][]{planRow("PLAN-TEST")}:new Object[0][] ,allSheets);}
    private byte[] workbook(Object[][] rev,Object[][] opex,Object[][] plan)throws Exception{return workbook(rev,opex,plan,true);}
    private byte[] workbook(Object[][] rev,Object[][] opex,Object[][] plan,boolean allSheets)throws Exception{
        try(XSSFWorkbook book=new XSSFWorkbook();ByteArrayOutputStream out=new ByteArrayOutputStream()){
            var ex=book.createSheet("Exhibition");var eh=ex.createRow(0);eh.createCell(0).setCellValue("Exhibition ID");eh.createCell(1).setCellValue("Exhibition Name");var er=ex.createRow(1);er.createCell(0).setCellValue("ITB-2027");er.createCell(1).setCellValue("ITB Berlin");
            if(allSheets){String[] txHeaders={"Transaction ID","Transaction Type","Description","Category","Amount","Service Start Date","Service End Date","Customer","Partner","Supplier","Original Transaction ID","Correction Reason","Other Explanation"};
                addSheet(book,"Revenue",txHeaders,rev);addSheet(book,"Operating Expenses",txHeaders,opex);addSheet(book,"Financial Plan",new String[]{"Plan ID","Planned Revenue","Planned Operating Expenses","Plan Period Start","Plan Period End"},plan);}
            book.write(out);return out.toByteArray();
        }
    }
    private void addSheet(XSSFWorkbook book,String name,String[] headers,Object[][] data){var sheet=book.createSheet(name);var h=sheet.createRow(0);for(int i=0;i<headers.length;i++)h.createCell(i).setCellValue(headers[i]);for(int r=0;r<data.length;r++){var row=sheet.createRow(r+1);for(int c=0;c<data[r].length;c++){Object value=data[r][c];if(value==null)continue;Cell cell=row.createCell(c);if(value instanceof Number n)cell.setCellValue(n.doubleValue());else if(value instanceof LocalDate d){cell.setCellValue(Date.from(d.atStartOfDay(java.time.ZoneId.systemDefault()).toInstant()));CellStyle style=book.createCellStyle();style.setDataFormat(book.getCreationHelper().createDataFormat().getFormat("dd.mm.yyyy"));cell.setCellStyle(style);}else cell.setCellValue(String.valueOf(value));}}}
    private static Object[] revenueRow(String id,String type,String category,double amount,String start,String end,String original,String reason){return revenueRow(id,type,category,amount,start,end,original,reason,"Description");}
    private static Object[] revenueRow(String id,String type,String category,double amount,String start,String end,String original,String reason,String description){return new Object[]{id,type,description,category,amount,LocalDate.parse(start),LocalDate.parse(end),null,null,null,original,reason,null};}
    private static Object[] expenseRow(String id,String type,String category,double amount,String start,String end,String original,String reason){return new Object[]{id,type,"Expense",category,amount,LocalDate.parse(start),LocalDate.parse(end),null,null,null,original,reason,null};}
    private static Object[] planRow(String id){return new Object[]{id,100.0,60.0,LocalDate.parse("2027-01-01"),LocalDate.parse("2027-12-31")};}
}
