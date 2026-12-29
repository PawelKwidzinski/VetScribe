package com.vetassistant.dictionary;

import java.util.Objects;
import java.util.UUID;

/** Volatile diagnosis code grounded in the SRW/VeNom catalog. */
public record DiagnosisCodeEntry(
        UUID diagnosisEntryId,
        UUID sessionId,
        String srwCode,
        String veNomCode,
        String officialPolishName,
        String latinName,
        String species,
        boolean validated) {
    public DiagnosisCodeEntry {
        Objects.requireNonNull(diagnosisEntryId, "diagnosisEntryId");
        Objects.requireNonNull(sessionId, "sessionId");
        Objects.requireNonNull(srwCode, "srwCode");
        Objects.requireNonNull(veNomCode, "veNomCode");
        Objects.requireNonNull(officialPolishName, "officialPolishName");
        Objects.requireNonNull(latinName, "latinName");
        Objects.requireNonNull(species, "species");
    }
}
