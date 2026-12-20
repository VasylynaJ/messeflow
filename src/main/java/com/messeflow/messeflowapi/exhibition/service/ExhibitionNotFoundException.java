package com.messeflow.messeflowapi.exhibition.service;

public class ExhibitionNotFoundException extends RuntimeException {
    public ExhibitionNotFoundException(Long id) { super("Exhibition with id " + id + " was not found"); }
}
