package com.messeflow.messeflowapi.imports.controller;

import com.messeflow.messeflowapi.imports.dto.*;
import com.messeflow.messeflowapi.imports.service.ImportService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.security.Principal;
import java.util.*;

@RestController
@RequestMapping("/api/imports")
public class ImportController {
    public record ConfirmRequest(@NotEmpty List<@NotNull Long> selectedRowIds) { }
    private final ImportService service;
    public ImportController(ImportService service){this.service=service;}
    @PostMapping(consumes=MediaType.MULTIPART_FORM_DATA_VALUE)
    public ImportBatchView upload(@RequestPart("file") MultipartFile file,Principal principal){return service.upload(file,principal==null?null:principal.getName());}
    @GetMapping("/{importId}") public ImportBatchView get(@PathVariable Long importId){return service.get(importId);}
    @GetMapping("/{importId}/preview") public List<ImportRowView> preview(@PathVariable Long importId){return service.preview(importId);}
    @PatchMapping("/{importId}/rows/{rowId}") public ImportRowView correct(@PathVariable Long importId,@PathVariable Long rowId,@RequestBody Map<String,Object> fields){return service.correct(importId,rowId,fields);}
    @PostMapping("/{importId}/rows/{rowId}/exclude") public ImportRowView exclude(@PathVariable Long importId,@PathVariable Long rowId){return service.exclude(importId,rowId);}
    @PostMapping("/{importId}/confirm") public ImportBatchView confirm(@PathVariable Long importId,@Valid @RequestBody ConfirmRequest request){try{return service.confirm(importId,request.selectedRowIds());}catch(com.messeflow.messeflowapi.imports.service.ImportPersistenceException ex){service.recordConfirmationFailure(importId,ex.getMessage());throw ex;}}
    @PostMapping("/{importId}/cancel") public ImportBatchView cancel(@PathVariable Long importId){return service.cancel(importId);}
}
