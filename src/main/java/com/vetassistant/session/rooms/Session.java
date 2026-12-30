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

    public Session withConsentGranted(Instant timestamp) {
        return new Session(
                sessionId,
                roomId,
                species,
                ConsentState.CONSENT_GRANTED,
                "v1.3",
                timestamp,
                clinicianOnly,
                true,
                RecordingState.ENDED,
                leaseToken,
                startedAt,
                endedAt,
                isApproved);
    }

    public Session withSpecies(Species selectedSpecies) {
        return new Session(
                sessionId,
                roomId,
                selectedSpecies,
                consentState,
                consentClauseVersion,
                consentTimestamp,
                clinicianOnly,
                oralConsent,
                recordingState,
                leaseToken,
                startedAt,
                endedAt,
                isApproved);
    }

    public Session withRecordingEnded(Instant timestamp) {
        return new Session(
                sessionId,
                roomId,
                species,
                consentState,
                consentClauseVersion,
                consentTimestamp,
                clinicianOnly,
                oralConsent,
                RecordingState.ENDED,
                leaseToken,
                startedAt,
                timestamp,
                isApproved);
    }

    public Session withRecordingCancelled(Instant timestamp) {
        return new Session(
                sessionId,
                roomId,
                species,
                consentState,
                consentClauseVersion,
                consentTimestamp,
                clinicianOnly,
                oralConsent,
                RecordingState.CANCELLED,
                leaseToken,
                startedAt,
                timestamp,
                isApproved);
    }

    public Session withConsentRevoked(Instant timestamp) {
        return new Session(
                sessionId,
                roomId,
                species,
                ConsentState.CONSENT_REVOKED,
                consentClauseVersion,
                consentTimestamp,
                clinicianOnly,
                null,
                RecordingState.PURGED,
                leaseToken,
                startedAt,
                timestamp,
                isApproved);
    }

    public Session withRecordingStarted(Instant timestamp) {
        return new Session(
                sessionId,
                roomId,
                species,
                consentState,
                consentClauseVersion,
                consentTimestamp,
                clinicianOnly,
                oralConsent,
                RecordingState.RECORDING,
                leaseToken,
                timestamp,
                null,
                isApproved);
    }

    /** Changes only the volatile lease capability, preserving every visit field. */
    public Session withLeaseToken(UUID leaseToken) {
        return new Session(
                sessionId,
                roomId,
                species,
                consentState,
                consentClauseVersion,
                consentTimestamp,
                clinicianOnly,
                oralConsent,
                recordingState,
                leaseToken,
                startedAt,
                endedAt,
                isApproved);
    }

    public Session withApproved(Instant timestamp) {
        return new Session(
                sessionId,
                roomId,
                species,
                consentState,
                consentClauseVersion,
                consentTimestamp,
                clinicianOnly,
                oralConsent,
                RecordingState.APPROVED,
                leaseToken,
                startedAt,
                timestamp,
                true);
    }
}
