package com.messeflow.messeflowapi.imports.service;
public class ImportWorkflowException extends RuntimeException { private final String code; public ImportWorkflowException(String code,String message){super(message);this.code=code;} public String getCode(){return code;} }
