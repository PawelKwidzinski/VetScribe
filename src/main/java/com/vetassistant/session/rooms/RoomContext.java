package com.vetassistant.session.rooms;

import java.util.UUID;

/** Volatile isolated context for one of the three clinic rooms. */
public record RoomContext(
        int roomId,
        UUID activeSessionId,
        Integer synthesisQueuePosition,
        UUID tabLeaseToken,
        boolean tabLocked) {
    public RoomContext {
        if (roomId < 1 || roomId > 3) {
            throw new IllegalArgumentException("roomId must be between 1 and 3");
        }
    }
}
