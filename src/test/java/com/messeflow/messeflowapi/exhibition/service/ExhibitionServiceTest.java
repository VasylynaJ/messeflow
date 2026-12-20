package com.messeflow.messeflowapi.exhibition.service;

import com.messeflow.messeflowapi.exhibition.catalogue.SupportedExhibitions;
import com.messeflow.messeflowapi.exhibition.dto.ExhibitionResponse;
import com.messeflow.messeflowapi.exhibition.entity.Exhibition;
import com.messeflow.messeflowapi.exhibition.repository.ExhibitionRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ExhibitionServiceTest {
    @Mock ExhibitionRepository repository;
    @InjectMocks ExhibitionService service;

    @Test
    void listsOnlyTheThreeSupportedExhibitionsInCatalogueOrder() {
        Exhibition demoA = exhibition("DEMO-A", "Demo Exhibition A", true);
        Exhibition itb = exhibition("ITB-2027", "ITB Berlin", false);
        Exhibition demoB = exhibition("DEMO-B", "Demo Exhibition B", true);
        Exhibition unsupported = exhibition("EXTRA", "Unsupported", false);
        when(repository.findAllByCodeIn(List.of("ITB-2027", "DEMO-A", "DEMO-B")))
                .thenReturn(List.of(demoB, unsupported, demoA, itb));

        List<ExhibitionResponse> result = service.findAll();

        assertEquals(3, result.size());
        assertEquals(List.of("ITB Berlin", "Demo Exhibition A", "Demo Exhibition B"),
                result.stream().map(ExhibitionResponse::name).toList());
        assertTrue(result.get(0).financialDataSynthetic());
        assertFalse(result.get(0).demoExhibition());
        assertTrue(result.get(1).demoExhibition());
        assertTrue(result.get(2).demoExhibition());
    }

    @Test
    void getsSupportedExhibitionByImmutableDatabaseIdentity() {
        Exhibition itb = exhibition("ITB-2027", "ITB Berlin", false);
        when(repository.findById(1L)).thenReturn(Optional.of(itb));

        assertEquals("ITB Berlin", service.findById(1L).name());
        verify(repository).findById(1L);
    }

    @Test
    void doesNotExposeUnsupportedDatabaseRowsById() {
        when(repository.findById(88L)).thenReturn(Optional.of(exhibition("EXTRA", "Unsupported", false)));

        assertThrows(ExhibitionNotFoundException.class, () -> service.findById(88L));
    }

    @Test
    void reportsMissingIdentity() {
        when(repository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(ExhibitionNotFoundException.class, () -> service.findById(99L));
    }

    private Exhibition exhibition(String code, String name, boolean demo) {
        Exhibition exhibition = new Exhibition();
        exhibition.setCode(code);
        exhibition.setName(name);
        exhibition.setDemoExhibition(demo);
        exhibition.setFinancialDataSynthetic(true);
        exhibition.setStartDate(LocalDate.of(2027, 3, 1));
        exhibition.setEndDate(LocalDate.of(2027, 3, 2));
        return exhibition;
    }
}
