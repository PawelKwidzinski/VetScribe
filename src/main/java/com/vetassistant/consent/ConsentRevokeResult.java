package com.vetassistant.consent;

import com.vetassistant.session.rooms.ConsentState;
import com.vetassistant.session.rooms.RecordingState;
import java.util.UUID;

/** Result of consent withdrawal and immediate RAM purge. */
public record ConsentRevokeResult(
        UUID sessionId,
        ConsentState consentState,
        RecordingState recordingState,
        double purgeLatencyMs,
        String purgeStatus,
        String bannerCitation,
        boolean clinicianNoteButtonAvailable) {
    public ConsentRevokeResult {
        if (consentState != ConsentState.CONSENT_REVOKED
                || recordingState != RecordingState.PURGED
                || !"RAM_PURGED_SUCCESS".equals(purgeStatus)
                || !"RODO Art. 17".equals(bannerCitation)) {
            throw new IllegalArgumentException("Invalid consent revocation result");
        }
        if (purgeLatencyMs < 0 || purgeLatencyMs >= 1000) {
            throw new IllegalArgumentException("Purge must complete in less than 1000 ms");
        }
    }
}
