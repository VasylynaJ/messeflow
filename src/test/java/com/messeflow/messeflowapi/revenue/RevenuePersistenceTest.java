package com.messeflow.messeflowapi.revenue;

import com.messeflow.messeflowapi.exhibition.repository.ExhibitionRepository;
import com.messeflow.messeflowapi.revenue.entity.RevenueStatus;
import com.messeflow.messeflowapi.revenue.repository.RevenueRepository;
import com.messeflow.messeflowapi.revenue.service.RevenueImportCommand;
import com.messeflow.messeflowapi.revenue.service.RevenueService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class RevenuePersistenceTest {
    @Autowired RevenueService service;
    @Autowired RevenueRepository repository;
    @Autowired ExhibitionRepository exhibitions;

    @Test void savesRevenueAgainstCatalogueDatabaseIdAndReadsItBack() {
        var exhibition = exhibitions.findByCode("ITB-2027").orElseThrow();
        var created = service.recordImported(new RevenueImportCommand("ITB-2027", "PERSIST-" + UUID.randomUUID(),
                "Standard", "Integration test revenue", "Sponsorship", new BigDecimal("125.50"),
                LocalDate.of(2027,3,1), LocalDate.of(2027,3,1), "Customer", "Partner", null, null, null, null, null),
                RevenueStatus.CONFIRMED_ELIGIBLE);

        var persisted = repository.findById(created.id()).orElseThrow();
        assertEquals(exhibition.getId(), persisted.getExhibition().getId());
        assertEquals(new BigDecimal("125.50"), persisted.getAmount());
        assertTrue(persisted.isFinancialDataSynthetic());
        assertEquals(1, service.findByExhibition(exhibition.getId()).stream()
                .filter(row -> row.id().equals(created.id())).count());
    }
}
