package com.messeflow.messeflowapi.controller;

import com.messeflow.messeflowapi.exhibition.service.ExhibitionNotFoundException;
import com.messeflow.messeflowapi.revenue.service.RevenueNotFoundException;
import com.messeflow.messeflowapi.revenue.service.RevenueValidationException;
import com.messeflow.messeflowapi.revenue.service.RevenueConflictException;
import com.messeflow.messeflowapi.expense.service.ExpenseNotFoundException;
import com.messeflow.messeflowapi.expense.service.ExpenseValidationException;
import com.messeflow.messeflowapi.expense.service.ExpenseConflictException;
import com.messeflow.messeflowapi.expense.service.ExpenseAllocationNotFoundException;
import com.messeflow.messeflowapi.financialplan.service.FinancialPlanNotFoundException;
import com.messeflow.messeflowapi.financialplan.service.FinancialPlanValidationException;
import com.messeflow.messeflowapi.financialplan.service.FinancialPlanConflictException;
import com.messeflow.messeflowapi.imports.service.ImportNotFoundException;
import com.messeflow.messeflowapi.imports.service.ImportWorkflowException;
import com.messeflow.messeflowapi.imports.service.ImportPersistenceException;
import com.messeflow.messeflowapi.analytics.service.AnalyticsValidationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import java.util.Map;
import java.util.TreeMap;

@RestControllerAdvice
public class ApiExceptionHandler {
    public record ApiError(int status, String error, String message, Map<String, String> fieldErrors) {}

    @ExceptionHandler(ImportNotFoundException.class)
    public ResponseEntity<ApiError> importNotFound(ImportNotFoundException exception) { return response(HttpStatus.NOT_FOUND, exception.getMessage(), Map.of()); }

    @ExceptionHandler(ImportWorkflowException.class)
    public ResponseEntity<ApiError> importWorkflow(ImportWorkflowException exception) {
        HttpStatus status = switch(exception.getCode()) {
            case "ROW_NOT_VALID", "BATCH_NOT_CONFIRMABLE", "BATCH_NOT_OPEN", "STATUS_DECISION_REQUIRED", "ROW_NOT_EDITABLE" -> HttpStatus.CONFLICT;
            default -> HttpStatus.BAD_REQUEST;
        };
        return response(status, exception.getMessage(), Map.of("code", exception.getCode()));
    }

    @ExceptionHandler(ImportPersistenceException.class)
    public ResponseEntity<ApiError> importPersistence(ImportPersistenceException exception) { return response(HttpStatus.CONFLICT, exception.getMessage(), Map.of()); }

    @ExceptionHandler(AnalyticsValidationException.class)
    public ResponseEntity<ApiError> analyticsValidation(AnalyticsValidationException exception) {
        return response(HttpStatus.BAD_REQUEST, exception.getMessage(), Map.of(exception.getField(), exception.getMessage()));
    }

    @ExceptionHandler(ExhibitionNotFoundException.class)
    public ResponseEntity<ApiError> notFound(ExhibitionNotFoundException exception) {
        return response(HttpStatus.NOT_FOUND, exception.getMessage(), Map.of());
    }

    @ExceptionHandler(RevenueNotFoundException.class)
    public ResponseEntity<ApiError> revenueNotFound(RevenueNotFoundException exception) {
        return response(HttpStatus.NOT_FOUND, exception.getMessage(), Map.of());
    }

    @ExceptionHandler(ExpenseNotFoundException.class)
    public ResponseEntity<ApiError> expenseNotFound(ExpenseNotFoundException exception) {
        return response(HttpStatus.NOT_FOUND, exception.getMessage(), Map.of());
    }

    @ExceptionHandler(ExpenseAllocationNotFoundException.class)
    public ResponseEntity<ApiError> expenseAllocationNotFound(ExpenseAllocationNotFoundException exception) {
        return response(HttpStatus.NOT_FOUND, exception.getMessage(), Map.of());
    }

    @ExceptionHandler(FinancialPlanNotFoundException.class)
    public ResponseEntity<ApiError> financialPlanNotFound(FinancialPlanNotFoundException exception) {
        return response(HttpStatus.NOT_FOUND, exception.getMessage(), Map.of());
    }

    @ExceptionHandler(RevenueValidationException.class)
    public ResponseEntity<ApiError> revenueValidation(RevenueValidationException exception) {
        return response(HttpStatus.BAD_REQUEST, exception.getMessage(), exception.getFieldErrors());
    }

    @ExceptionHandler(RevenueConflictException.class)
    public ResponseEntity<ApiError> revenueConflict(RevenueConflictException exception) {
        return response(HttpStatus.CONFLICT, exception.getMessage(), Map.of());
    }

    @ExceptionHandler(ExpenseValidationException.class)
    public ResponseEntity<ApiError> expenseValidation(ExpenseValidationException exception) {
        return response(HttpStatus.BAD_REQUEST, exception.getMessage(), exception.getFieldErrors());
    }

    @ExceptionHandler(ExpenseConflictException.class)
    public ResponseEntity<ApiError> expenseConflict(ExpenseConflictException exception) {
        return response(HttpStatus.CONFLICT, exception.getMessage(), Map.of());
    }

    @ExceptionHandler(FinancialPlanValidationException.class)
    public ResponseEntity<ApiError> financialPlanValidation(FinancialPlanValidationException exception) {
        return response(HttpStatus.BAD_REQUEST, exception.getMessage(), exception.getFieldErrors());
    }

    @ExceptionHandler(FinancialPlanConflictException.class)
    public ResponseEntity<ApiError> financialPlanConflict(FinancialPlanConflictException exception) {
        return response(HttpStatus.CONFLICT, exception.getMessage(), Map.of());
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiError> integrityViolation(DataIntegrityViolationException exception) {
        return response(HttpStatus.CONFLICT, "The request conflicts with existing data", Map.of());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> validation(MethodArgumentNotValidException exception) {
        Map<String, String> errors = new TreeMap<>();
        for (FieldError fieldError : exception.getBindingResult().getFieldErrors()) {
            errors.putIfAbsent(fieldError.getField(), fieldError.getDefaultMessage());
        }
        return response(HttpStatus.BAD_REQUEST, "Request validation failed", errors);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiError> unreadable(HttpMessageNotReadableException exception) {
        return response(HttpStatus.BAD_REQUEST, "Request body is missing or malformed", Map.of());
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ApiError> missingParameter(MissingServletRequestParameterException exception) {
        return response(HttpStatus.BAD_REQUEST, "Required request parameter is missing: " + exception.getParameterName(), Map.of(exception.getParameterName(), "Required parameter"));
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiError> invalidParameter(MethodArgumentTypeMismatchException exception) {
        String name = exception.getName();
        return response(HttpStatus.BAD_REQUEST, "Request parameter or path value is invalid", Map.of(name, "Invalid value"));
    }

    private ResponseEntity<ApiError> response(HttpStatus status, String message, Map<String, String> fields) {
        return ResponseEntity.status(status).body(new ApiError(status.value(), status.getReasonPhrase(), message, fields));
    }
}
