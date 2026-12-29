package com.vetassistant.dictionary;

/** Raised when a submitted SRW code is absent from the catalog. */
public class DiagnosisCodeUnknownException extends RuntimeException {
    public DiagnosisCodeUnknownException() {
        super("DIAGNOSIS_CODE_UNKNOWN");
    }
}
