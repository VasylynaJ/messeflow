package com.messeflow.messeflowapi.imports.service;

import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;
import com.messeflow.messeflowapi.exhibition.catalogue.SupportedExhibitions;
import com.messeflow.messeflowapi.exhibition.entity.Exhibition;
import com.messeflow.messeflowapi.exhibition.repository.ExhibitionRepository;
import com.messeflow.messeflowapi.financialplan.service.*;
import com.messeflow.messeflowapi.imports.dto.*;
import com.messeflow.messeflowapi.imports.entity.*;
import com.messeflow.messeflowapi.imports.repository.*;
import com.messeflow.messeflowapi.revenue.service.*;
import com.messeflow.messeflowapi.expense.service.*;
import com.messeflow.messeflowapi.revenue.repository.RevenueRepository;
import com.messeflow.messeflowapi.expense.repository.OperatingExpenseRepository;
import com.messeflow.messeflowapi.financialplan.repository.FinancialPlanRepository;
import org.apache.poi.ss.usermodel.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class ImportService {
    private static final List<String> SHEETS=List.of("Exhibition","Revenue","Operating Expenses","Financial Plan");
    private static final Map<String,List<String>> HEADERS=Map.of(
        "Exhibition",List.of("Exhibition ID","Exhibition Name"),
        "Revenue",List.of("Transaction ID","Transaction Type","Description","Category","Amount","Service Start Date","Service End Date","Customer","Partner","Supplier","Original Transaction ID","Correction Reason","Other Explanation"),
        "Operating Expenses",List.of("Transaction ID","Transaction Type","Description","Category","Amount","Service Start Date","Service End Date","Customer","Partner","Supplier","Original Transaction ID","Correction Reason","Other Explanation"),
        "Financial Plan",List.of("Plan ID","Planned Revenue","Planned Operating Expenses","Plan Period Start","Plan Period End"));
    private final ImportBatchRepository batches; private final ImportRowRepository rows; private final ExhibitionRepository exhibitions;
    private final RevenueRepository revenueRows; private final OperatingExpenseRepository expenseRows; private final FinancialPlanRepository planRows;
    private final FinancialPlanService plans; private final RevenueService revenue; private final OperatingExpenseService expenses; private final ObjectMapper json;
    public ImportService(ImportBatchRepository batches,ImportRowRepository rows,ExhibitionRepository exhibitions,FinancialPlanService plans,RevenueService revenue,OperatingExpenseService expenses,RevenueRepository revenueRows,OperatingExpenseRepository expenseRows,FinancialPlanRepository planRows,ObjectMapper json){this.batches=batches;this.rows=rows;this.exhibitions=exhibitions;this.plans=plans;this.revenue=revenue;this.expenses=expenses;this.revenueRows=revenueRows;this.expenseRows=expenseRows;this.planRows=planRows;this.json=json;}

    @Transactional
    public ImportBatchView upload(MultipartFile file,String user){
        String filename=file==null?null:file.getOriginalFilename();
        if(file==null)throw new ImportWorkflowException("FILE_REQUIRED","A workbook file is required");
        if(filename==null)filename="unknown-file";
        filename=filename.replace('\\','/'); filename=filename.substring(filename.lastIndexOf('/')+1);
        ImportBatch batch=batches.saveAndFlush(new ImportBatch("UNRESOLVED",filename,user,Instant.now()));
        if(file.isEmpty()){batch.fail("A non-empty .xlsx workbook is required");return view(batches.save(batch));}
        if(!filename.toLowerCase(Locale.ROOT).endsWith(".xlsx")){batch.fail("Only .xlsx files are supported");return view(batches.save(batch));}
        try(InputStream in=file.getInputStream(); Workbook workbook=WorkbookFactory.create(in)){
            if(workbook.getNumberOfSheets()!=4)throw new ImportWorkflowException("SHEETS","Workbook must contain exactly Exhibition, Revenue, Operating Expenses, and Financial Plan sheets");
            Set<String> names=new HashSet<>();for(int i=0;i<4;i++)names.add(workbook.getSheetName(i));
            if(!names.equals(new HashSet<>(SHEETS)))throw new ImportWorkflowException("SHEETS","Workbook must contain exactly Exhibition, Revenue, Operating Expenses, and Financial Plan sheets");
            Map<String,Object> exhibit=readSingleExhibition(workbook.getSheet("Exhibition"),batch);
            String code=normalized(text(exhibit.get("Exhibition ID"))), name=normalized(text(exhibit.get("Exhibition Name")));
            Exhibition existing=SupportedExhibitions.containsCode(code)?exhibitions.findByCode(code).orElse(null):null;
            if(existing==null)throw new ImportWorkflowException("EXHIBITION_CODE","Exhibition ID must match a supported catalogue code");
            if(!normalized(existing.getName()).equals(name))throw new ImportWorkflowException("EXHIBITION_NAME","Exhibition Name must match the selected catalogue Exhibition");
            batch.setExhibition(existing);batch.setExhibitionCode(code);
            // Store a code on the immutable batch record through its initial value; the catalogue FK is the internal identity.
            readFinancialSheet(workbook.getSheet("Revenue"),ImportRowType.REVENUE,batch);
            readFinancialSheet(workbook.getSheet("Operating Expenses"),ImportRowType.OPERATING_EXPENSE,batch);
            readFinancialSheet(workbook.getSheet("Financial Plan"),ImportRowType.FINANCIAL_PLAN,batch);
            batches.save(batch);
            reclassify(batch.getId());
            return view(batch);
        }catch(ImportWorkflowException ex){batch.fail(ex.getMessage());batches.save(batch);return view(batch);}
        catch(Exception ex){batch.fail("Workbook could not be read as a valid .xlsx file");batches.save(batch);return view(batch);}
    }

    @Transactional(readOnly=true) public ImportBatchView get(Long id){return view(requireBatch(id));}
    @Transactional(readOnly=true) public List<ImportRowView> preview(Long id){requireBatch(id);return rows.findAllByBatch_IdOrderBySourceRowNumber(id).stream().map(this::rowView).toList();}

    @Transactional public ImportRowView correct(Long batchId,Long rowId,Map<String,Object> changes){
        ImportBatch batch=requireMutable(batchId);ImportRow row=requireRow(batchId,rowId);
        if(row.getStatus()!=ImportRowStatus.INVALID)throw new ImportWorkflowException("ROW_NOT_EDITABLE","Only Invalid rows can be corrected");
        Set<String> allowed=Set.of("Description","Category","Amount","Service Start Date","Service End Date","Customer","Partner","Supplier","Correction Reason");
        if(changes==null||changes.isEmpty()||!allowed.containsAll(changes.keySet()))throw new ImportWorkflowException("FIELD_NOT_EDITABLE","One or more fields are outside the approved correction allowlist");
        if(changes.containsKey("Amount")&&!(changes.get("Amount") instanceof Number))throw new ImportWorkflowException("FIELD_TYPE_INVALID","Amount correction must be a JSON number");
        for(String key:List.of("Description","Category","Service Start Date","Service End Date","Customer","Partner","Supplier","Correction Reason"))if(changes.containsKey(key)&&changes.get(key)!=null&&!(changes.get(key) instanceof String))throw new ImportWorkflowException("FIELD_TYPE_INVALID",key+" correction must be text");
        Map<String,Object> payload=readMap(row.getPayload());payload.putAll(changes);
        // Keep accepting the existing ISO input while also accepting the dd.MM.yyyy
        // representation shown in the import preview. Store dates canonically as ISO.
        for(String key:List.of("Service Start Date","Service End Date")) if(changes.containsKey(key)&&changes.get(key) instanceof String value) {
            String normalized=normalizeCorrectionDate(value);
            if(normalized!=null) payload.put(key,normalized);
        }
        List<String> errors=validate(row.getType(),payload);
        row.update(errors.isEmpty()?ImportRowStatus.VALID:ImportRowStatus.INVALID,write(payload),write(errors));rows.save(row);reclassify(batchId);return rowView(row);
    }
    @Transactional public ImportRowView exclude(Long batchId,Long rowId){requireMutable(batchId);ImportRow row=requireRow(batchId,rowId);row.update(ImportRowStatus.EXCLUDED,row.getPayload(),write(List.of("Excluded by user")));rows.save(row);return rowView(row);}
    @Transactional public ImportBatchView cancel(Long id){ImportBatch batch=requireMutable(id);batch.cancel();return view(batches.save(batch));}

    @Transactional public ImportBatchView confirm(Long id,List<Long> selected){
        ImportBatch batch=batches.findLockedById(id).orElseThrow(()->new ImportNotFoundException(id));
        if(batch.getStatus()!=ImportBatchStatus.PREVIEW_READY)throw new ImportWorkflowException("BATCH_NOT_CONFIRMABLE","Only a preview-ready batch can be confirmed");
        if(selected==null||selected.isEmpty())throw new ImportWorkflowException("NO_ROWS_SELECTED","Select at least one Valid row to import");
        List<ImportRow> chosen=new ArrayList<>();
        for(Long rowId:selected){ImportRow row=requireRow(id,rowId);if(row.getStatus()!=ImportRowStatus.VALID)throw new ImportWorkflowException("ROW_NOT_VALID","Only Valid rows can be selected for import");chosen.add(row);}
        if(new HashSet<>(selected).size()!=selected.size())throw new ImportWorkflowException("DUPLICATE_SELECTION","A row may be selected only once");
        try {
            for(ImportRow row:chosen){Map<String,Object> p=readMap(row.getPayload());Long recordId;
                switch(row.getType()) {
                    case REVENUE -> recordId=revenue.recordImported(new RevenueImportCommand(batch.getExhibitionCode(),text(p.get("Transaction ID")),text(p.get("Transaction Type")),text(p.get("Description")),text(p.get("Category")),decimal(p.get("Amount")),LocalDate.parse(text(p.get("Service Start Date"))),LocalDate.parse(text(p.get("Service End Date"))),text(p.get("Customer")),text(p.get("Partner")),text(p.get("Supplier")),text(p.get("Original Transaction ID")),text(p.get("Correction Reason")),text(p.get("Other Explanation")),null),com.messeflow.messeflowapi.revenue.entity.RevenueStatus.PENDING_CONFIRMATION).id();
                    case OPERATING_EXPENSE -> recordId=expenses.recordImported(new ExpenseImportCommand(batch.getExhibitionCode(),text(p.get("Transaction ID")),text(p.get("Transaction Type")),text(p.get("Description")),text(p.get("Category")),decimal(p.get("Amount")),LocalDate.parse(text(p.get("Service Start Date"))),LocalDate.parse(text(p.get("Service End Date"))),text(p.get("Customer")),text(p.get("Partner")),text(p.get("Supplier")),text(p.get("Original Transaction ID")),text(p.get("Correction Reason")),text(p.get("Other Explanation")),null),com.messeflow.messeflowapi.expense.entity.ExpenseStatus.PENDING_CONFIRMATION).id();
                    case FINANCIAL_PLAN -> recordId=plans.recordImportedDraft(new FinancialPlanImportCommand(batch.getExhibitionCode(),text(p.get("Plan ID")),decimal(p.get("Planned Revenue")),decimal(p.get("Planned Operating Expenses")),LocalDate.parse(text(p.get("Plan Period Start"))),LocalDate.parse(text(p.get("Plan Period End"))))).id();
                    default -> throw new IllegalStateException("Unsupported imported row type");
                }
                row.markImported(recordId);rows.save(row);
            }
        } catch(RuntimeException failure) { throw new ImportPersistenceException("Import confirmation failed; no selected records were saved",failure); }
        batch.confirm(Instant.now());batches.save(batch);return view(batch);
    }

    @Transactional(propagation=org.springframework.transaction.annotation.Propagation.REQUIRES_NEW)
    public void recordConfirmationFailure(Long id,String reason){batches.findById(id).ifPresent(batch->{if(batch.getStatus()==ImportBatchStatus.PREVIEW_READY){batch.fail(reason);batches.save(batch);}});}

    private Map<String,Object> readSingleExhibition(Sheet sheet,ImportBatch batch){
        if(sheet==null)throw new ImportWorkflowException("MISSING_SHEET","Exhibition sheet is required");
        Map<String,Integer> headers=header(sheet,List.of("Exhibition ID","Exhibition Name"),batch);Map<String,Object> found=null;
        for(int i=1;i<=sheet.getLastRowNum();i++){Row row=sheet.getRow(i);if(blank(row))continue;if(found!=null)throw new ImportWorkflowException("EXHIBITION_ROWS","Exhibition sheet must contain exactly one non-empty data row");found=readRow(row,headers,List.of("Exhibition ID","Exhibition Name"));}
        if(found==null)throw new ImportWorkflowException("EXHIBITION_ROWS","Exhibition sheet must contain exactly one non-empty data row");return found;
    }
    private void readFinancialSheet(Sheet sheet,ImportRowType type,ImportBatch batch){
        List<String> required=HEADERS.get(sheet.getSheetName());Map<String,Integer> headers=header(sheet,required,batch);
        for(int i=1;i<=sheet.getLastRowNum();i++){Row row=sheet.getRow(i);if(blank(row))continue;Map<String,Object> payload=readRow(row,headers,required);List<String> errors=validate(type,payload);
            rows.save(new ImportRow(batch,type,errors.isEmpty()?ImportRowStatus.VALID:ImportRowStatus.INVALID,i+1,write(payload),write(errors)));}
    }
    private Map<String,Integer> header(Sheet sheet,List<String> required,ImportBatch batch){
        if(sheet==null)throw new ImportWorkflowException("MISSING_SHEET","A required business sheet is missing");Row row=sheet.getRow(0);if(row==null)throw new ImportWorkflowException("MISSING_HEADERS","Required worksheet headers are missing");
        Map<String,Integer> map=new HashMap<>();for(Cell c:row){String value=cellText(c);if(value!=null&&!value.isBlank())map.put(value.trim(),c.getColumnIndex());}
        map.keySet().stream().filter(h->!required.contains(h)).forEach(h->batch.addWarning("Ignored unknown column in "+sheet.getSheetName()+": "+h));
        List<String> missing=required.stream().filter(h->!map.containsKey(h)).toList();if(!missing.isEmpty())throw new ImportWorkflowException("MISSING_HEADERS","Missing required columns in "+sheet.getSheetName()+": "+String.join(", ",missing));return map;
    }
    private Map<String,Object> readRow(Row row,Map<String,Integer> columns,List<String> fields){Map<String,Object> values=new LinkedHashMap<>();for(String field:fields){Cell c=row.getCell(columns.get(field),Row.MissingCellPolicy.RETURN_BLANK_AS_NULL);values.put(field,cellValue(c,field));}return values;}
    private Object cellValue(Cell c,String field){if(c==null)return null;if(field.toLowerCase(Locale.ROOT).contains("date")){if(c.getCellType()!=CellType.NUMERIC||!DateUtil.isCellDateFormatted(c))return "INVALID_DATE:"+String.valueOf(cellText(c));return DateUtil.getLocalDateTime(c.getNumericCellValue()).toLocalDate().toString();}
        if(field.equals("Amount")||field.startsWith("Planned ")){if(c.getCellType()==CellType.NUMERIC)return BigDecimal.valueOf(c.getNumericCellValue()).stripTrailingZeros().toPlainString();return "INVALID_NUMBER:"+String.valueOf(cellText(c));}
        if(Set.of("Transaction ID","Original Transaction ID","Plan ID","Exhibition ID").contains(field)&&c.getCellType()!=CellType.STRING)return "INVALID_TEXT:"+String.valueOf(cellText(c));
        return cellText(c);
    }
    private String cellText(Cell c){if(c==null)return null;return switch(c.getCellType()){case STRING->c.getStringCellValue();case NUMERIC->DateUtil.isCellDateFormatted(c)?DateUtil.getLocalDateTime(c.getNumericCellValue()).toLocalDate().toString():BigDecimal.valueOf(c.getNumericCellValue()).stripTrailingZeros().toPlainString();case BOOLEAN->Boolean.toString(c.getBooleanCellValue());case FORMULA->c.getCellFormula();default->null;};}
    private boolean blank(Row row){if(row==null)return true;for(Cell c:row)if(c.getCellType()!=CellType.BLANK&&cellText(c)!=null&&!cellText(c).isBlank())return false;return true;}

    private List<String> validate(ImportRowType type,Map<String,Object> p){List<String> e=new ArrayList<>();
        if(type==ImportRowType.FINANCIAL_PLAN){required(p,"Plan ID",e);if(text(p.get("Plan ID"))!=null&&text(p.get("Plan ID")).startsWith("INVALID_TEXT:"))e.add("Plan ID must be stored as text");required(p,"Planned Revenue",e);required(p,"Planned Operating Expenses",e);date(p,"Plan Period Start",e);date(p,"Plan Period End",e);amount(p,"Planned Revenue",false,e);amount(p,"Planned Operating Expenses",false,e);range(p,"Plan Period Start","Plan Period End",e);if(text(p.get("Plan ID"))!=null&&text(p.get("Plan ID")).trim().length()>50)e.add("Plan ID must not exceed 50 characters");}
        else {required(p,"Transaction ID",e);required(p,"Transaction Type",e);required(p,"Description",e);required(p,"Category",e);required(p,"Amount",e);date(p,"Service Start Date",e);date(p,"Service End Date",e);range(p,"Service Start Date","Service End Date",e);
            String tx=text(p.get("Transaction Type"));if(tx!=null&&!Set.of("Standard","Refund","Correction","Other").contains(tx.trim()))e.add("Transaction Type must be Standard, Refund, Correction, or Other");
            if(text(p.get("Transaction ID"))!=null&&text(p.get("Transaction ID")).startsWith("INVALID_TEXT:"))e.add("Transaction ID must be stored as text");
            if(text(p.get("Original Transaction ID"))!=null&&text(p.get("Original Transaction ID")).startsWith("INVALID_TEXT:"))e.add("Original Transaction ID must be stored as text");
            String desc=text(p.get("Description"));if(desc!=null&&(desc.trim().isEmpty()||desc.trim().length()>500))e.add("Description must contain 1 to 500 characters");
            String category=text(p.get("Category"));if(category!=null){Set<String> valid=type==ImportRowType.REVENUE?Set.of("Exhibition Space Rental","Ticket Sales","Sponsorship","Advertising","Additional Services","Other Exhibition Revenue"):com.messeflow.messeflowapi.expense.entity.ExpenseCategory.APPROVED;if(!valid.contains(category.trim()))e.add("Category must use an approved "+(type==ImportRowType.REVENUE?"Revenue":"Operating Expense")+" category");}
            for(String field:List.of("Customer","Partner","Supplier")){String v=text(p.get(field));if(v!=null&&v.trim().length()>150)e.add(field+" must not exceed 150 characters");}
            amount(p,"Amount",true,e);if(("Refund".equals(tx)||"Correction".equals(tx))){required(p,"Original Transaction ID",e);required(p,"Correction Reason",e);}else {try{if(new BigDecimal(text(p.get("Amount"))).signum()<0)e.add("Negative amounts are permitted only for Refund or Correction");}catch(Exception ignored){}}
            if(("Other".equals(tx)||"Other Exhibition Revenue".equals(category)||"Other Exhibition Expenses".equals(category))&&blankText(p.get("Other Explanation")))e.add("Other Explanation is required for Other transactions or categories");
            String explanation=text(p.get("Other Explanation"));if(explanation!=null&&explanation.trim().length()>250)e.add("Other Explanation must not exceed 250 characters");
        }return e.stream().distinct().toList();
    }
    private void required(Map<String,Object> p,String key,List<String> e){if(blankText(p.get(key)))e.add(key+" is required");}
    private void date(Map<String,Object> p,String key,List<String> e){String s=text(p.get(key));if(s==null)return;if(s.startsWith("INVALID_DATE:")){e.add(key+" must be a native Excel date");return;}try{LocalDate.parse(s.trim());}catch(Exception ex){e.add(key+" must be a native Excel date");}}
    private void range(Map<String,Object> p,String start,String end,List<String> e){try{if(LocalDate.parse(text(p.get(end))).isBefore(LocalDate.parse(text(p.get(start)))) )e.add(end+" cannot precede "+start);}catch(Exception ignored){}}
    private String normalizeCorrectionDate(String value){
        String normalized=value.trim();
        try{return LocalDate.parse(normalized).toString();}catch(Exception ignored){}
        try{return LocalDate.parse(normalized,java.time.format.DateTimeFormatter.ofPattern("dd.MM.uuuu")).toString();}catch(Exception ignored){}
        return normalized;
    }
    private void amount(Map<String,Object> p,String key,boolean nonzero,List<String> e){String value=text(p.get(key));if(value==null)return;if(value.startsWith("INVALID_NUMBER:")){e.add(key+" must be a numeric Excel cell");return;}try{BigDecimal n=new BigDecimal(value.trim());if(n.scale()>2)e.add(key+" may have at most two decimal places");if(nonzero&&n.signum()==0)e.add(key+" cannot be zero");if(!nonzero&&n.signum()<0)e.add(key+" must not be negative");}catch(Exception ex){e.add(key+" must be numeric");}}
    private boolean blankText(Object v){return text(v)==null||text(v).trim().isEmpty();} private String text(Object v){return v==null?null:String.valueOf(v);}
    private BigDecimal decimal(Object v){return new BigDecimal(text(v));}
    private ImportBatch requireBatch(Long id){return batches.findById(id).orElseThrow(()->new ImportNotFoundException(id));}
    private ImportBatch requireMutable(Long id){ImportBatch b=requireBatch(id);if(b.getStatus()!=ImportBatchStatus.PREVIEW_READY)throw new ImportWorkflowException("BATCH_NOT_OPEN","Batch is no longer open for preview changes");return b;}
    private ImportRow requireRow(Long batch,Long row){return rows.findAllByBatch_IdOrderBySourceRowNumber(batch).stream().filter(r->r.getId().equals(row)).findFirst().orElseThrow(()->new ImportWorkflowException("ROW_NOT_FOUND","Import row was not found in this batch"));}
    private void reclassify(Long batchId){
        ImportBatch batch=requireBatch(batchId);List<ImportRow> all=rows.findAllByBatch_IdOrderBySourceRowNumber(batchId);
        // Re-run group classification after every correction; only non-excluded rows participate.
        for(ImportRow row:all)if(row.getStatus()==ImportRowStatus.DUPLICATE||row.getStatus()==ImportRowStatus.CONFLICT)row.update(ImportRowStatus.VALID,row.getPayload(),write(List.of()));
        Map<String,List<ImportRow>> groups=all.stream().filter(r->r.getStatus()!=ImportRowStatus.EXCLUDED)
            .filter(r->!blankText(readMap(r.getPayload()).get(r.getType()==ImportRowType.FINANCIAL_PLAN?"Plan ID":"Transaction ID")))
            .collect(Collectors.groupingBy(r->r.getType()+":"+normalized(text(readMap(r.getPayload()).get(r.getType()==ImportRowType.FINANCIAL_PLAN?"Plan ID":"Transaction ID"))).toLowerCase(Locale.ROOT)));
        for(List<ImportRow> group:groups.values()){
            if(group.size()>1){boolean identical=group.stream().map(r->canonical(readMap(r.getPayload()),r.getType())).distinct().count()==1;
                if(group.get(0).getType()==ImportRowType.FINANCIAL_PLAN){for(ImportRow r:group){r.update(ImportRowStatus.INVALID,r.getPayload(),write(List.of("Plan ID must be unique within this workbook")));rows.save(r);}continue;}
                for(int i=0;i<group.size();i++){ImportRow r=group.get(i);ImportRowStatus state=identical?(i==0?ImportRowStatus.VALID:ImportRowStatus.DUPLICATE):ImportRowStatus.CONFLICT;
                    r.update(state,r.getPayload(),write(List.of(identical?"Repeated identical identifier in this workbook":"Rows with this identifier contain different data")));rows.save(r);}
            }
        }
        for(ImportRow row:all)if(row.getStatus()==ImportRowStatus.VALID){Map<String,Object> p=readMap(row.getPayload());String key=normalized(text(p.get(row.getType()==ImportRowType.FINANCIAL_PLAN?"Plan ID":"Transaction ID"))).toLowerCase(Locale.ROOT);
            if(row.getType()==ImportRowType.FINANCIAL_PLAN){if(planRows.findByExhibition_IdAndPlanId(batch.getExhibition().getId(),text(p.get("Plan ID")).trim()).isPresent()){row.update(ImportRowStatus.INVALID,row.getPayload(),write(List.of("Plan ID already exists for this Exhibition")));rows.save(row);}}
            else if(row.getType()==ImportRowType.REVENUE){var existing=revenueRows.findByExhibition_IdAndTransactionIdKey(batch.getExhibition().getId(),key);if(existing.isPresent()){var r=existing.get();Map<String,Object> stored=Map.ofEntries(Map.entry("Transaction ID",r.getTransactionId()),Map.entry("Transaction Type",r.getTransactionType().name()),Map.entry("Description",r.getDescription()),Map.entry("Category",r.getCategory().label()),Map.entry("Amount",r.getAmount()),Map.entry("Service Start Date",r.getServiceStartDate()),Map.entry("Service End Date",r.getServiceEndDate()),Map.entry("Customer",nullSafe(r.getCustomer())),Map.entry("Partner",nullSafe(r.getPartner())),Map.entry("Supplier",nullSafe(r.getSupplier())),Map.entry("Original Transaction ID",nullSafe(r.getOriginalTransactionId())),Map.entry("Correction Reason",nullSafe(r.getCorrectionReason())),Map.entry("Other Explanation",nullSafe(r.getOtherExplanation())));markDatabaseDuplicate(row,p,stored);}}
            else {var existing=expenseRows.findByExhibition_IdAndTransactionIdKey(batch.getExhibition().getId(),key);if(existing.isPresent()){var r=existing.get();Map<String,Object> stored=Map.ofEntries(Map.entry("Transaction ID",r.getTransactionId()),Map.entry("Transaction Type",r.getTransactionType().name()),Map.entry("Description",r.getDescription()),Map.entry("Category",r.getCategory()),Map.entry("Amount",r.getAmount()),Map.entry("Service Start Date",r.getServiceStartDate()),Map.entry("Service End Date",r.getServiceEndDate()),Map.entry("Customer",nullSafe(r.getCustomer())),Map.entry("Partner",nullSafe(r.getPartner())),Map.entry("Supplier",nullSafe(r.getSupplier())),Map.entry("Original Transaction ID",nullSafe(r.getOriginalTransactionId())),Map.entry("Correction Reason",nullSafe(r.getCorrectionReason())),Map.entry("Other Explanation",nullSafe(r.getOtherExplanation())));markDatabaseDuplicate(row,p,stored);}}
        }
    }
    private void markDatabaseDuplicate(ImportRow row,Map<String,Object> incoming,Map<String,Object> stored){boolean same=canonical(incoming,row.getType()).equals(canonical(stored,row.getType()));row.update(same?ImportRowStatus.DUPLICATE:ImportRowStatus.CONFLICT,row.getPayload(),write(List.of(same?"Identical record already exists in this Exhibition":"Transaction ID exists with different data; existing records are not overwritten")));rows.save(row);}
    private Object nullSafe(Object value){return value==null?"":value;}
    private Map<String,Object> canonical(Map<String,Object> source,ImportRowType type){Map<String,Object> result=new TreeMap<>();source.forEach((key,value)->{String v=normalized(text(value));if(v==null)v="";if(!v.isEmpty()&&(key.equals("Amount")||key.startsWith("Planned ")))try{v=new BigDecimal(v).setScale(2).toPlainString();}catch(Exception ignored){}if(key.equals("Transaction ID")||key.equals("Original Transaction ID"))v=v.toLowerCase(Locale.ROOT);result.put(key,v);});return result;}
    private String normalized(String value){return value==null?null:value.trim().replaceAll("\\s+"," ");}
    private ImportBatchView view(ImportBatch b){Map<String,Long> counts=rows.findAllByBatch_IdOrderBySourceRowNumber(b.getId()).stream().collect(Collectors.groupingBy(r->r.getStatus().name(),Collectors.counting()));List<String> warnings=b.getWarningDetails()==null?List.of():b.getWarningDetails().lines().toList();return new ImportBatchView(b.getId(),b.getExhibition()==null?null:b.getExhibition().getId(),b.getExhibitionCode(),b.getFilename(),b.getStatus(),b.getUploadedAt(),b.getConfirmedAt(),b.getFailureDetails(),warnings,counts);}
    private ImportRowView rowView(ImportRow r){Map<String,Object> fields=new LinkedHashMap<>(readMap(r.getPayload()));fields.replaceAll((key,value)->{String s=text(value);if(s!=null&&(s.startsWith("INVALID_DATE:")||s.startsWith("INVALID_NUMBER:")||s.startsWith("INVALID_TEXT:")))return s.substring(s.indexOf(':')+1);return value;});for(String key:List.of("Service Start Date","Service End Date","Plan Period Start","Plan Period End")){Object raw=fields.get(key);if(raw!=null)try{fields.put(key,LocalDate.parse(text(raw)).format(java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy")));}catch(Exception ignored){}}return new ImportRowView(r.getId(),r.getSourceRowNumber(),r.getType(),r.getStatus(),r.getPersistedRecordId(),fields,readErrors(r.getErrors()));}
    private Map<String,Object> readMap(String raw){try{return json.readValue(raw,new TypeReference<>(){});}catch(Exception e){throw new IllegalStateException(e);}}
    private List<String> readErrors(String raw){try{return json.readValue(raw,new TypeReference<>(){});}catch(Exception e){return List.of("Stored validation details could not be read");}}
    private String write(Object o){try{return json.writeValueAsString(o);}catch(Exception e){throw new IllegalStateException(e);}}
}
