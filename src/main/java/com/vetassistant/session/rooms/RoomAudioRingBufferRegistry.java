package com.vetassistant.session.rooms;

import java.util.concurrent.ConcurrentHashMap;

/** Isolated volatile ring buffer per clinic room. */
public class RoomAudioRingBufferRegistry {
    private final ConcurrentHashMap<Integer, RoomAudioRingBuffer> buffers =
            new ConcurrentHashMap<>();

    public RoomAudioRingBuffer get(int roomId) {
        if (roomId < 1 || roomId > 3) {
            throw new IllegalArgumentException("roomId must be between 1 and 3");
        }
        return buffers.computeIfAbsent(
                roomId,
                ignored -> new RoomAudioRingBuffer(roomId, RoomAudioRingBuffer.MAX_CAPACITY_BYTES));
    }
}
