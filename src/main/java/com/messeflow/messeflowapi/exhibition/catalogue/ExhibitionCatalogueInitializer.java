package com.messeflow.messeflowapi.exhibition.catalogue;

import com.messeflow.messeflowapi.exhibition.entity.Exhibition;
import com.messeflow.messeflowapi.exhibition.repository.ExhibitionRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Applies an additive, repeat-safe schema/data migration for the fixed MVP catalogue. */
@Component
public class ExhibitionCatalogueInitializer implements ApplicationRunner {
    private final JdbcTemplate jdbcTemplate;
    private final ExhibitionRepository repository;

    public ExhibitionCatalogueInitializer(JdbcTemplate jdbcTemplate, ExhibitionRepository repository) {
        this.jdbcTemplate = jdbcTemplate;
        this.repository = repository;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        relaxLegacyCatalogueColumns();
        for (SupportedExhibitions.Entry entry : SupportedExhibitions.ALL) {
            ensureEntry(entry);
        }
    }

    private void relaxLegacyCatalogueColumns() {
        // Existing values are retained; only NOT NULL constraints are relaxed for newly seeded rows.
        jdbcTemplate.execute("ALTER TABLE exhibitions ALTER COLUMN start_date DROP NOT NULL");
        jdbcTemplate.execute("ALTER TABLE exhibitions ALTER COLUMN end_date DROP NOT NULL");
        jdbcTemplate.execute("ALTER TABLE exhibitions ALTER COLUMN status DROP NOT NULL");
        jdbcTemplate.execute("ALTER TABLE exhibitions ADD COLUMN IF NOT EXISTS demo_exhibition BOOLEAN");
        jdbcTemplate.execute("ALTER TABLE exhibitions ADD COLUMN IF NOT EXISTS financial_data_synthetic BOOLEAN");
    }

    private void ensureEntry(SupportedExhibitions.Entry definition) {
        Exhibition exhibition = repository.findByCode(definition.code()).orElse(null);
        if (exhibition == null) {
            if ("ITB-2027".equals(definition.code()) && repository.findById(1L).isPresent()) {
                throw new IllegalStateException("Exhibition ID 1 exists but is not the expected ITB Berlin record; refusing to replace it");
            }
            exhibition = new Exhibition();
            exhibition.setCode(definition.code());
            exhibition.setName(definition.name());
            exhibition.setDemoExhibition(definition.demoExhibition());
            exhibition.setFinancialDataSynthetic(definition.financialDataSynthetic());
            repository.save(exhibition);
            return;
        }

        if (!definition.name().equals(exhibition.getName())) {
            throw new IllegalStateException("Catalogue code " + definition.code() + " is already assigned to a different exhibition name");
        }
        if ("ITB-2027".equals(definition.code()) && !Long.valueOf(1L).equals(exhibition.getId())) {
            throw new IllegalStateException("The existing ITB Berlin catalogue record is not ID 1; refusing to change its identity");
        }

        // Only backfill the new classification columns; preserve the existing identity and business fields.
        boolean changed = false;
        if (exhibition.getDemoExhibition() == null) {
            exhibition.setDemoExhibition(definition.demoExhibition());
            changed = true;
        } else if (exhibition.getDemoExhibition() != definition.demoExhibition()) {
            throw new IllegalStateException("Existing demo classification conflicts with the approved catalogue for " + definition.code());
        }
        if (exhibition.getFinancialDataSynthetic() == null) {
            exhibition.setFinancialDataSynthetic(definition.financialDataSynthetic());
            changed = true;
        } else if (exhibition.getFinancialDataSynthetic() != definition.financialDataSynthetic()) {
            throw new IllegalStateException("Existing synthetic-data classification conflicts with the approved catalogue for " + definition.code());
        }
        if (changed) {
            repository.save(exhibition);
        }
    }
}
