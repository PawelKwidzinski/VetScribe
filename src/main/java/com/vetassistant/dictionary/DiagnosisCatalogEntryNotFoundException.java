package com.vetassistant.dictionary;

/** Raised when an SRW code is not present in the boot-loaded catalog. */
public class DiagnosisCatalogEntryNotFoundException extends RuntimeException {
    public DiagnosisCatalogEntryNotFoundException(String srwCode) {
        super("Diagnosis catalog entry not found: " + srwCode);
    }
}
