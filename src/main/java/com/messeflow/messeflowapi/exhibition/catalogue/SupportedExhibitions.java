package com.messeflow.messeflowapi.exhibition.catalogue;

import java.util.List;

/** Fixed MVP catalogue and technical identifiers. */
public final class SupportedExhibitions {
    public record Entry(String code, String name, boolean demoExhibition, boolean financialDataSynthetic) {}

    public static final List<Entry> ALL = List.of(
            new Entry("ITB-2027", "ITB Berlin", false, true),
            new Entry("DEMO-A", "Demo Exhibition A", true, true),
            new Entry("DEMO-B", "Demo Exhibition B", true, true)
    );

    private SupportedExhibitions() {}

    public static boolean containsCode(String code) {
        return ALL.stream().anyMatch(entry -> entry.code().equals(code));
    }
}
