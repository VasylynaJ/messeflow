package com.messeflow.messeflowapi.imports.dto;
import com.messeflow.messeflowapi.imports.entity.*;
import java.time.Instant;
import java.util.Map;
public record ImportBatchView(Long id,Long exhibitionId,String exhibitionCode,String filename,ImportBatchStatus status,Instant uploadedAt,Instant confirmedAt,String failureDetails,java.util.List<String> warnings,Map<String,Long> rowCounts) { }
