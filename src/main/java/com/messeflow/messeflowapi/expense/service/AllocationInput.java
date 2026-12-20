package com.messeflow.messeflowapi.expense.service;

import java.math.BigDecimal;

public record AllocationInput(Long exhibitionId, BigDecimal driverValue) { }
