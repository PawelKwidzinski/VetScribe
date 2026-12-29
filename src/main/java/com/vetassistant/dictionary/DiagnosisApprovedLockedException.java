package com.vetassistant.dictionary;

/** Raised when diagnosis data is edited after note approval. */
public class DiagnosisApprovedLockedException extends RuntimeException {
    public DiagnosisApprovedLockedException() {
        super("SOAP_APPROVED_LOCKED");
    }
}
