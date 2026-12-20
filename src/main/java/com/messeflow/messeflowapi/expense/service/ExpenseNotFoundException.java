package com.messeflow.messeflowapi.expense.service;

public class ExpenseNotFoundException extends RuntimeException {
    public ExpenseNotFoundException(Long id){super("Operating Expense with ID "+id+" was not found");}
}
