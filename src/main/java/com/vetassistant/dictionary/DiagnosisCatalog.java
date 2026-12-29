package com.vetassistant.dictionary;

import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/** Read-only-after-boot SRW/VeNom catalog keyed by SRW code. */
public final class DiagnosisCatalog {
    private final ConcurrentHashMap<String, DiagnosisCatalogEntry> entries;

    public DiagnosisCatalog(ConcurrentHashMap<String, DiagnosisCatalogEntry> entries) {
        this.entries = Objects.requireNonNull(entries, "entries");
    }

    public Optional<DiagnosisCatalogEntry> findBySrWCode(String srwCode) {
        return Optional.ofNullable(entries.get(srwCode));
    }

    public int size() {
        return entries.size();
    }

    public ConcurrentHashMap<String, DiagnosisCatalogEntry> entries() {
        return entries;
    }
}
