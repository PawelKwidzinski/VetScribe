package com.vetassistant.session.rooms;

import java.util.UUID;

/** Request to create a volatile consultation session. */
public record CreateSessionRequest(int roomId, Species species, UUID leaseToken) {
    public CreateSessionRequest(int roomId, Species species) {
        this(roomId, species, null);
    }
}
