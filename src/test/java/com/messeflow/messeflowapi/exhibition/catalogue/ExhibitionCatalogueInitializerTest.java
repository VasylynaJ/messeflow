package com.messeflow.messeflowapi.exhibition.catalogue;

import com.messeflow.messeflowapi.exhibition.entity.Exhibition;
import com.messeflow.messeflowapi.exhibition.repository.ExhibitionRepository;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.util.ReflectionTestUtils;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ExhibitionCatalogueInitializerTest {
    private final JdbcTemplate jdbcTemplate = mock(JdbcTemplate.class);
    private final ExhibitionRepository repository = mock(ExhibitionRepository.class);
    private final ExhibitionCatalogueInitializer initializer =
            new ExhibitionCatalogueInitializer(jdbcTemplate, repository);

    @Test
    void seedsMissingDemosAndOnlyAddsMetadataToExistingItbRecord() throws Exception {
        Exhibition existingItb = new Exhibition();
        ReflectionTestUtils.setField(existingItb, "id", 1L);
        existingItb.setName("ITB Berlin");
        existingItb.setCode("ITB-2027");
        existingItb.setStartDate(LocalDate.of(2027, 3, 9));
        existingItb.setEndDate(LocalDate.of(2027, 3, 11));
        existingItb.setVenue("Messe Berlin");
        existingItb.setCity("Berlin");
        existingItb.setStatus("PLANNED");

        when(repository.findByCode("ITB-2027")).thenReturn(Optional.of(existingItb));
        when(repository.findByCode("DEMO-A")).thenReturn(Optional.empty());
        when(repository.findByCode("DEMO-B")).thenReturn(Optional.empty());
        when(repository.findById(1L)).thenReturn(Optional.of(existingItb));
        List<Exhibition> inserted = new ArrayList<>();
        when(repository.save(any(Exhibition.class))).thenAnswer(invocation -> {
            Exhibition exhibition = invocation.getArgument(0);
            inserted.add(exhibition);
            return exhibition;
        });

        initializer.run(null);

        assertEquals(1L, (Long) ReflectionTestUtils.getField(existingItb, "id"));
        assertEquals("ITB Berlin", existingItb.getName());
        assertEquals("ITB-2027", existingItb.getCode());
        assertEquals(LocalDate.of(2027, 3, 9), existingItb.getStartDate());
        assertEquals(LocalDate.of(2027, 3, 11), existingItb.getEndDate());
        assertEquals("Messe Berlin", existingItb.getVenue());
        assertEquals("Berlin", existingItb.getCity());
        assertEquals("PLANNED", existingItb.getStatus());
        assertFalse(existingItb.getDemoExhibition());
        assertTrue(existingItb.getFinancialDataSynthetic());
        assertEquals(3, inserted.size());
        assertSame(existingItb, inserted.get(0));
        assertSeededDemo(inserted.get(1), "DEMO-A", "Demo Exhibition A");
        assertSeededDemo(inserted.get(2), "DEMO-B", "Demo Exhibition B");
        verify(repository).save(existingItb);
    }

    @Test
    void refusesToReplaceAConflictingIdOneRecord() {
        when(repository.findByCode("ITB-2027")).thenReturn(Optional.empty());
        when(repository.findById(1L)).thenReturn(Optional.of(new Exhibition()));

        assertThrows(IllegalStateException.class, () -> initializer.run(null));
        verify(repository, never()).save(any());
    }

    private void assertSeededDemo(Exhibition exhibition, String code, String name) {
        assertEquals(code, exhibition.getCode());
        assertEquals(name, exhibition.getName());
        assertTrue(exhibition.getDemoExhibition());
        assertTrue(exhibition.getFinancialDataSynthetic());
        assertNull(exhibition.getStartDate());
        assertNull(exhibition.getEndDate());
        assertNull(exhibition.getVenue());
        assertNull(exhibition.getCity());
        assertNull(exhibition.getStatus());
    }
}
