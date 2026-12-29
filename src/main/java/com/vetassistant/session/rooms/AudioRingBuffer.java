package com.vetassistant.session.rooms;

import java.util.Objects;
import java.util.UUID;

/** Volatile per-room 16 kHz mono PCM16 ring buffer with a 30-minute ceiling. */
public record AudioRingBuffer(
        UUID bufferId,
        int roomId,
        int sampleRate,
        int maxDurationSeconds,
        int capacityBytes,
        byte[] frames,
        boolean isPurged) {
    public static final int SAMPLE_RATE = 16_000;
    public static final int MAX_DURATION_SECONDS = 1_800;
    public static final int MAX_CAPACITY_BYTES = 57_600_000;

    public AudioRingBuffer {
        Objects.requireNonNull(bufferId, "bufferId");
        Objects.requireNonNull(frames, "frames");
        if (roomId < 1 || roomId > 3) {
            throw new IllegalArgumentException("roomId must be between 1 and 3");
        }
        if (sampleRate != SAMPLE_RATE) {
            throw new IllegalArgumentException("Audio ring buffers must use 16 kHz PCM16");
        }
        if (maxDurationSeconds <= 0 || maxDurationSeconds > MAX_DURATION_SECONDS) {
            throw new IllegalArgumentException("maxDurationSeconds exceeds the 30-minute cap");
        }
        if (capacityBytes <= 0 || capacityBytes > MAX_CAPACITY_BYTES) {
            throw new IllegalArgumentException("capacityBytes exceeds the per-room memory ceiling");
        }
    }
}
