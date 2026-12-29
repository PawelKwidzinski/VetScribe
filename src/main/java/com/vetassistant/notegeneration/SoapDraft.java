package com.vetassistant.notegeneration;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** Volatile SOAP draft; raw output is never persisted before approval. */
public record SoapDraft(
        UUID draftId,
        UUID sessionId,
        String sectionS,
        String sectionO,
        String sectionA,
        String sectionP,
        boolean approved,
        Instant approvedTimestamp,
        int revisionCount,
        Instant lastModifiedAt) {
    public SoapDraft {
        Objects.requireNonNull(draftId, "draftId");
        Objects.requireNonNull(sessionId, "sessionId");
        Objects.requireNonNull(sectionS, "sectionS");
        Objects.requireNonNull(sectionO, "sectionO");
        Objects.requireNonNull(sectionA, "sectionA");
        Objects.requireNonNull(sectionP, "sectionP");
        Objects.requireNonNull(lastModifiedAt, "lastModifiedAt");
        if (revisionCount < 0) {
            throw new IllegalArgumentException("revisionCount must not be negative");
        }
    }
}
