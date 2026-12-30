package com.vetassistant.session.rooms;

import java.util.UUID;

/** OpenAPI RoomStatus DTO; all values are volatile and room-scoped. */
public record RoomStatus(
        int roomId,
        String route,
        boolean occupancy,
        UUID activeSessionId,
        RecordingState sessionState,
        Integer synthesisQueuePosition,
        UUID tabLeaseToken,
        boolean tabLocked,
        boolean lockBannerVisible) {
    public RoomStatus {
        RoomContextRegistry.validateRoomId(roomId);
        if (route == null || !route.equals("/rooms/" + roomId)) {
            throw new IllegalArgumentException("route must match the room");
        }
    }
}
