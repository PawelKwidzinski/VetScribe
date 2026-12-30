package com.vetassistant.session.rooms;

import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/** Isolated volatile ring buffer per clinic room. */
public class RoomAudioRingBufferRegistry {
    private final ConcurrentHashMap<Integer, RoomAudioRingBuffer> buffers =
            new ConcurrentHashMap<>();

    public RoomAudioRingBuffer get(int roomId) {
        RoomContextRegistry.validateRoomId(roomId);
        return buffers.computeIfAbsent(
                roomId,
                ignored -> new RoomAudioRingBuffer(roomId, RoomAudioRingBuffer.MAX_CAPACITY_BYTES));
    }

    /** Inspects a room without allocating its large ring buffer just to render status. */
    public Optional<RoomAudioRingBuffer> find(int roomId) {
        RoomContextRegistry.validateRoomId(roomId);
        return Optional.ofNullable(buffers.get(roomId));
    }
}
