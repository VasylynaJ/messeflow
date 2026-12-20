package com.messeflow.messeflowapi.financialplan;

import com.messeflow.messeflowapi.exhibition.repository.ExhibitionRepository;
import com.messeflow.messeflowapi.financialplan.entity.FinancialPlanStatus;
import com.messeflow.messeflowapi.financialplan.repository.FinancialPlanRepository;
import com.messeflow.messeflowapi.financialplan.service.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class FinancialPlanPersistenceTest {
    @Autowired FinancialPlanService service;
    @Autowired FinancialPlanRepository plans;
    @Autowired ExhibitionRepository exhibitions;
    @Autowired MockMvc mockMvc;

    @Test void persistsPlanApprovesWithoutOverwriteAndServesReadQueries() throws Exception {
        var exhibition=exhibitions.findByCode("ITB-2027").orElseThrow();
        var start=LocalDate.of(2027,1,1);var end=LocalDate.of(2027,12,31);
        var one=service.recordImportedDraft(new FinancialPlanImportCommand("ITB-2027","TEST-"+UUID.randomUUID(),new BigDecimal("120000.00"),new BigDecimal("80000.00"),start,end));
        var two=service.recordImportedDraft(new FinancialPlanImportCommand("ITB-2027","TEST-"+UUID.randomUUID(),new BigDecimal("125000.00"),new BigDecimal("81000.00"),start,end));
        assertEquals(exhibition.getId(),one.exhibitionId());assertTrue(one.financialDataSynthetic());
        assertEquals(new BigDecimal("40000.00"),one.plannedOperatingProfit());assertEquals("Draft",one.status());
        service.approve(one.id());service.approve(two.id());
        assertEquals(FinancialPlanStatus.APPROVED,plans.findById(one.id()).orElseThrow().getStatus());
        mockMvc.perform(get("/api/financial-plans/{id}",one.id()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.planId").value(one.planId()))
                .andExpect(jsonPath("$.plannedOperatingProfit").value(40000.0));
        mockMvc.perform(get("/api/exhibitions/{id}/financial-plans/resolution",exhibition.getId())
                        .queryParam("periodStart",start.toString()).queryParam("periodEnd",end.toString()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.resolution").value("AMBIGUOUS"))
                .andExpect(jsonPath("$.financialPlanAchievementBlocked").value(true))
                .andExpect(jsonPath("$.selectedPlan").doesNotExist());
        mockMvc.perform(get("/api/exhibitions/{id}/financial-plans",exhibition.getId()))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].status").value("Approved"));
    }
}
