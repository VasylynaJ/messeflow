package com.messeflow.messeflowapi.expense.service;

public class ExpenseAllocationNotFoundException extends RuntimeException {
    public ExpenseAllocationNotFoundException(Long id) { super("Expense allocation not found: " + id); }
}
