package com.vetassistant.session.rooms;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** Volatile consultation state; no patient or owner identity is stored. */
public record Session(
        UUID sessionId,
        int roomId,
        Species species,
        ConsentState consentState,
        String consentClauseVersion,
        Instant consentTimestamp,
        boolean clinicianOnly,
        Boolean oralConsent,
        RecordingState recordingState,
        UUID leaseToken,
        Instant startedAt,
        Instant endedAt,
        boolean isApproved) {
    public Session {
        Objects.requireNonNull(sessionId, "sessionId");
        Objects.requireNonNull(species, "species");
        Objects.requireNonNull(consentState, "consentState");
        Objects.requireNonNull(recordingState, "recordingState");
        if (roomId < 1 || roomId > 3) {
            throw new IllegalArgumentException("roomId must be between 1 and 3");
        }
        if (consentClauseVersion != null && !"v1.3".equals(consentClauseVersion)) {
            throw new IllegalArgumentException("Unsupported consent clause version");
        }
    }
}
