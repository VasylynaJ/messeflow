package com.messeflow.messeflowapi.imports.dto;
import com.messeflow.messeflowapi.imports.entity.*;
import java.util.Map;
public record ImportRowView(Long id,int sourceRowNumber,ImportRowType type,ImportRowStatus status,Long persistedRecordId,Map<String,Object> fields,java.util.List<String> errors) { }
