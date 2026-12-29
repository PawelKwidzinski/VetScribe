package com.vetassistant.session.rooms;

import java.util.UUID;

/** Request for a clinician-only post-visit session. */
public record ClinicianNoteRequest(int roomId, Species species, UUID leaseToken) {
    public ClinicianNoteRequest {
        if (roomId < 1 || roomId > 3) {
            throw new IllegalArgumentException("roomId must be between 1 and 3");
        }
    }
}
