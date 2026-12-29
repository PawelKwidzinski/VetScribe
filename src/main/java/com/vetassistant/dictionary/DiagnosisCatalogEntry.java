package com.vetassistant.dictionary;

import java.util.Objects;

/** Static SRW/VeNom catalog entry; no patient identity is present. */
public record DiagnosisCatalogEntry(
        String srwCode,
        String category,
        String officialPolishName,
        String latinName,
        String veNomCode,
        String species,
        String diagnosticStatus,
        String estimatedPrevalence) {
    public DiagnosisCatalogEntry {
        Objects.requireNonNull(srwCode, "srwCode");
        Objects.requireNonNull(category, "category");
        Objects.requireNonNull(officialPolishName, "officialPolishName");
        Objects.requireNonNull(latinName, "latinName");
        Objects.requireNonNull(veNomCode, "veNomCode");
        Objects.requireNonNull(species, "species");
        Objects.requireNonNull(diagnosticStatus, "diagnosticStatus");
        Objects.requireNonNull(estimatedPrevalence, "estimatedPrevalence");
    }
}
