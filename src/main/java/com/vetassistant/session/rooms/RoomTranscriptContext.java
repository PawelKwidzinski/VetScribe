package com.vetassistant.session.rooms;

import java.util.UUID;

/** Transcript context metrics for the active session in one room. */
public record RoomTranscriptContext(int roomId, UUID sessionId, int segmentCount) {
    public RoomTranscriptContext {
        RoomContextRegistry.validateRoomId(roomId);
        if (segmentCount < 0) {
            throw new IllegalArgumentException("segmentCount must not be negative");
        }
    }
}
