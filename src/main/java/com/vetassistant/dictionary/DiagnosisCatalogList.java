package com.vetassistant.dictionary;

import java.util.List;
import java.util.Objects;

/** Page of SRW/VeNom catalog entries; no patient or clinical session data. */
public record DiagnosisCatalogList(List<DiagnosisCatalogEntry> entries) {
    public DiagnosisCatalogList {
        Objects.requireNonNull(entries, "entries");
        entries = List.copyOf(entries);
    }
}
