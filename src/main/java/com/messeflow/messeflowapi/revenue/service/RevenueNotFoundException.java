package com.messeflow.messeflowapi.revenue.service;

public class RevenueNotFoundException extends RuntimeException {
    public RevenueNotFoundException(Long id) { super("Revenue record with ID " + id + " was not found"); }
}
