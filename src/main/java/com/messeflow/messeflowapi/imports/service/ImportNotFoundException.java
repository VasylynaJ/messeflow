package com.messeflow.messeflowapi.imports.service;
public class ImportNotFoundException extends RuntimeException { public ImportNotFoundException(Long id){super("Import batch "+id+" was not found");} }
