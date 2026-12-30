package com.vetassistant.session.rooms;

/** Non-clinical audio buffer metrics for one room. */
public record RoomAudioContext(
        int roomId,
        int capacityBytes,
        int sizeBytes,
        int pendingFrames,
        int pendingBytes,
        boolean purged) {
    public RoomAudioContext {
        RoomContextRegistry.validateRoomId(roomId);
    }
}
