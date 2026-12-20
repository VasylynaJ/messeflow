package com.messeflow.messeflowapi.expense;

import com.messeflow.messeflowapi.exhibition.repository.ExhibitionRepository;
import com.messeflow.messeflowapi.expense.entity.*;
import com.messeflow.messeflowapi.expense.repository.*;
import com.messeflow.messeflowapi.expense.service.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class OperatingExpensePersistenceTest {
    @Autowired OperatingExpenseService service;
    @Autowired OperatingExpenseRepository expenses;
    @Autowired ExhibitionRepository exhibitions;
    @Autowired MockMvc mockMvc;

    @Test void persistsExpenseAndConfirmedSharedAllocationAgainstExhibitionIds() throws Exception {
        var itb=exhibitions.findByCode("ITB-2027").orElseThrow();
        var demo=exhibitions.findByCode("DEMO-A").orElseThrow();
        var created=service.recordImported(new ExpenseImportCommand("ITB-2027","OPEX-"+UUID.randomUUID(),"Standard",
                "Venue services",ExpenseCategory.VENUE_FACILITIES,new BigDecimal("100.00"),LocalDate.of(2027,3,1),
                LocalDate.of(2027,3,31),null,null,"Messe Partner",null,null,null,null),ExpenseStatus.CONFIRMED_ELIGIBLE);
        assertEquals(itb.getId(),created.exhibitionId()); assertTrue(created.financialDataSynthetic());
        var proposal=service.proposeSharedAllocation(created.id(),AllocationDriver.ACTUAL_USAGE,
                List.of(new AllocationInput(itb.getId(),BigDecimal.ONE),new AllocationInput(demo.getId(),BigDecimal.ONE)));
        var approved=service.confirmAllocation(proposal.id());
        assertEquals("CONFIRMED",approved.status());
        var targetSummary=service.summarize(demo.getId(),LocalDate.of(2027,3,1),LocalDate.of(2027,3,31));
        assertEquals(new BigDecimal("50.00"),targetSummary.confirmedExpenses());
        assertEquals(created.transactionId(),expenses.findById(created.id()).orElseThrow().getTransactionId());
        assertEquals(new BigDecimal("100.00"),approved.portions().stream().map(p->p.allocatedAmount()).reduce(BigDecimal.ZERO,BigDecimal::add));
        mockMvc.perform(get("/api/expenses/{expenseId}",created.id()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.transactionId").value(created.transactionId()));
        mockMvc.perform(get("/api/exhibitions/{id}/expenses/summary",demo.getId())
                        .queryParam("periodStart","2027-03-01").queryParam("periodEnd","2027-03-31"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.confirmedExpenses").value(50.0));
        mockMvc.perform(get("/api/exhibitions/{id}/expenses/shared-allocations",demo.getId()))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].portions[0].exhibitionCode").value("DEMO-A"));
    }
}
