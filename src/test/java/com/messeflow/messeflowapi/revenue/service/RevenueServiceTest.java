package com.messeflow.messeflowapi.revenue.service;

import com.messeflow.messeflowapi.exhibition.entity.Exhibition;
import com.messeflow.messeflowapi.exhibition.repository.ExhibitionRepository;
import com.messeflow.messeflowapi.revenue.controller.RevenueController;
import com.messeflow.messeflowapi.revenue.entity.*;
import com.messeflow.messeflowapi.revenue.repository.RevenueRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.bind.annotation.*;
import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class RevenueServiceTest {
    private RevenueRepository repository;
    private ExhibitionRepository exhibitionRepository;
    private RevenueService service;
    private Exhibition itb;

    @BeforeEach void setUp() {
        repository = mock(RevenueRepository.class); exhibitionRepository = mock(ExhibitionRepository.class);
        service = new RevenueService(repository, exhibitionRepository);
        itb = exhibition("ITB-2027", true, 1L);
        when(exhibitionRepository.findByCode("ITB-2027")).thenReturn(Optional.of(itb));
        when(exhibitionRepository.findById(1L)).thenReturn(Optional.of(itb));
        when(repository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(repository.findAllByExhibition_IdOrderById(1L)).thenReturn(List.of());
    }

    @Test void acceptsStandardRevenue() { assertEquals("Standard", record(command("Standard", "Sponsorship", "100.00", null, null, null)).transactionType()); }
    @Test void acceptsOtherWithExplanation() { assertEquals("Equipment hire", record(command("Other", "Sponsorship", "50", null, null, "Equipment hire")).otherExplanation()); }
    @Test void acceptsRefundWithSameExhibitionOriginal() {
        when(repository.findByExhibition_IdAndTransactionIdKey(1L, "base-1")).thenReturn(Optional.of(original(itb, "BASE-1")));
        assertEquals("BASE-1", record(command("Refund", "Sponsorship", "-12", "BASE-1", "Partial refund", null)).originalTransactionId());
    }
    @Test void acceptsCorrectionWithSameExhibitionOriginal() {
        when(repository.findByExhibition_IdAndTransactionIdKey(1L, "base-1")).thenReturn(Optional.of(original(itb, "BASE-1")));
        assertEquals("Correction", record(command("Correction", "Sponsorship", "3", "BASE-1", "Reason", null)).transactionType());
    }
    @Test void rejectsZeroAmount() { assertThrows(RevenueValidationException.class, () -> record(command("Standard", "Sponsorship", "0", null, null, null))); }
    @Test void rejectsNegativeStandard() { assertThrows(RevenueValidationException.class, () -> record(command("Standard", "Sponsorship", "-1", null, null, null))); }
    @Test void rejectsZeroAdjustmentAmount() {
        when(repository.findByExhibition_IdAndTransactionIdKey(1L, "base-1")).thenReturn(Optional.of(original(itb, "BASE-1")));
        assertThrows(RevenueValidationException.class, () -> record(command("Refund", "Sponsorship", "0", "BASE-1", "Reason", null)));
    }
    @Test void rejectsMissingOriginalId() { assertThrows(RevenueValidationException.class, () -> record(command("Refund", "Sponsorship", "-1", null, "Reason", null))); }
    @Test void rejectsOriginalFromAnotherExhibition() {
        Exhibition other = exhibition("DEMO-A", true, 2L);
        when(repository.findByExhibition_IdAndTransactionIdKey(1L, "base-1")).thenReturn(Optional.empty());
        assertThrows(RevenueValidationException.class, () -> record(command("Correction", "Sponsorship", "-1", "BASE-1", "Reason", null)));
        verify(repository).findByExhibition_IdAndTransactionIdKey(1L, "base-1");
    }
    @Test void rejectsBlankCorrectionReason() {
        when(repository.findByExhibition_IdAndTransactionIdKey(1L, "base-1")).thenReturn(Optional.of(original(itb, "BASE-1")));
        assertThrows(RevenueValidationException.class, () -> record(command("Refund", "Sponsorship", "-1", "BASE-1", "  ", null)));
    }
    @Test void rejectsMissingOtherExplanation() { assertThrows(RevenueValidationException.class, () -> record(command("Other", "Sponsorship", "1", null, null, null))); }
    @Test void rejectsEndDateBeforeStartDate() {
        RevenueImportCommand c = command("Standard", "Sponsorship", "1", null, null, null);
        c = new RevenueImportCommand(c.exhibitionCode(), c.transactionId(), c.transactionType(), c.description(), c.category(), c.amount(), LocalDate.of(2027,3,2), LocalDate.of(2027,3,1), null,null,null,null,null,null,null);
        RevenueImportCommand bad = c;
        assertThrows(RevenueValidationException.class, () -> service.recordImported(bad, RevenueStatus.CONFIRMED_ELIGIBLE));
    }
    @Test void excludesPendingRevenueFromConfirmedTotals() {
        when(repository.findAllByExhibition_IdOrderById(1L)).thenReturn(List.of(row(itb, "P", RevenueStatus.PENDING_CONFIRMATION, "20.00")));
        var result = service.summarize(1L, LocalDate.of(2027,3,1), LocalDate.of(2027,3,31));
        assertNull(result.confirmedRevenue()); assertEquals(new BigDecimal("20.00"), result.pendingRevenue()); assertTrue(result.incomplete());
    }
    @Test void excludesPendingClosedPeriodAdjustmentFromConfirmedTotals() {
        when(repository.findAllByExhibition_IdOrderById(1L)).thenReturn(List.of(row(itb, "R", RevenueStatus.PENDING_CLOSED_PERIOD_REVIEW, "-20.00")));
        var result = service.summarize(1L, LocalDate.of(2027,3,1), LocalDate.of(2027,3,31));
        assertNull(result.confirmedRevenue()); assertEquals(new BigDecimal("-20.00"), result.pendingRevenue());
    }
    @Test void inheritsSyntheticClassificationFromExhibition() { assertTrue(record(command("Standard", "Sponsorship", "1", null,null,null)).financialDataSynthetic()); }
    @Test void transactionIdHasNoMutationMethod() {
        assertTrue(Arrays.stream(Revenue.class.getMethods()).noneMatch(m -> m.getName().equals("setTransactionId")));
    }
    @Test void pendingRevenueCanBeConfirmedWithEvidence() {
        Revenue pending = row(itb, "PENDING", RevenueStatus.PENDING_CONFIRMATION, "5.00");
        when(repository.findById(45L)).thenReturn(Optional.of(pending));
        assertEquals(RevenueStatus.CONFIRMED_ELIGIBLE.name(), service.confirm(45L, "Accepted service milestone").status());
        assertEquals("Accepted service milestone", pending.getEvidenceReferenceOrDescription());
    }
    @Test void confirmationRequiresEvidence() {
        when(repository.findById(45L)).thenReturn(Optional.of(row(itb, "PENDING", RevenueStatus.PENDING_CONFIRMATION, "5.00")));
        assertThrows(RevenueValidationException.class, () -> service.confirm(45L, "  "));
    }
    @Test void readQueryReturnsRecords() {
        Revenue saved = row(itb, "R1", RevenueStatus.CONFIRMED_ELIGIBLE, "10.00");
        when(repository.findAllByExhibition_IdOrderById(1L)).thenReturn(List.of(saved));
        assertEquals(1, service.findByExhibition(1L).size());
    }
    @Test void onlyConfirmationWorkflowRoutesAreExposedForRevenueWrites() {
        Set<String> allowed=Set.of("/api/revenue/{revenueId}/confirm","/api/revenue/{revenueId}/confirm-closed-period-adjustment");
        for (Method method : RevenueController.class.getDeclaredMethods()) {
            PostMapping post=method.getAnnotation(PostMapping.class);
            if(post!=null) assertTrue(Arrays.asList(post.value()).stream().anyMatch(allowed::contains));
            assertNull(method.getAnnotation(PutMapping.class));
            assertNull(method.getAnnotation(PatchMapping.class)); assertNull(method.getAnnotation(DeleteMapping.class));
        }
    }

    private com.messeflow.messeflowapi.revenue.dto.RevenueResponse record(RevenueImportCommand c) {
        return service.recordImported(c, RevenueStatus.CONFIRMED_ELIGIBLE);
    }
    private RevenueImportCommand command(String type, String category, String amount, String original, String reason, String explanation) {
        return new RevenueImportCommand("ITB-2027", "TX-" + UUID.randomUUID(), type, "Valid description", category,
                new BigDecimal(amount), LocalDate.of(2027,3,1), LocalDate.of(2027,3,1), "Customer", "Partner", null, original, reason, explanation, null);
    }
    private Exhibition exhibition(String code, boolean synthetic, Long id) {
        Exhibition e = new Exhibition(); e.setCode(code); e.setName(code); e.setFinancialDataSynthetic(synthetic);
        try { var f = Exhibition.class.getDeclaredField("id"); f.setAccessible(true); f.set(e, id); } catch (ReflectiveOperationException ex) { throw new RuntimeException(ex); }
        return e;
    }
    private Revenue original(Exhibition e, String id) {
        return new Revenue(e, id, id.toLowerCase(Locale.ROOT), RevenueTransactionType.Standard, "Original", RevenueCategory.SPONSORSHIP,
                new BigDecimal("100.00"), LocalDate.of(2027,3,1), LocalDate.of(2027,3,1), null,null,null,null,null,null,null,null,
                RevenueStatus.CONFIRMED_ELIGIBLE, java.time.Instant.now());
    }
    private Revenue row(Exhibition e, String id, RevenueStatus status, String amount) {
        return new Revenue(e,id,id.toLowerCase(Locale.ROOT), status == RevenueStatus.PENDING_CLOSED_PERIOD_REVIEW ? RevenueTransactionType.Refund : RevenueTransactionType.Standard,
                "Description", RevenueCategory.SPONSORSHIP,new BigDecimal(amount),LocalDate.of(2027,3,1),LocalDate.of(2027,3,1),null,null,null,null,null,null,null,null,status,java.time.Instant.now());
    }
}
