package com.vetassistant.asrorchestration;

import com.vetassistant.session.rooms.SpeakerRole;
import java.util.Objects;
import java.util.UUID;

/** Volatile ordered ASR transcript segment. */
public record TranscriptSegment(
        UUID segmentId,
        UUID sessionId,
        int roomId,
        int sequenceOrder,
        String text,
        int utteranceStartMs,
        int utteranceEndMs,
        SpeakerRole speakerRole,
        boolean confidenceAccepted) {
    public TranscriptSegment {
        Objects.requireNonNull(segmentId, "segmentId");
        Objects.requireNonNull(sessionId, "sessionId");
        Objects.requireNonNull(text, "text");
        if (roomId < 1 || roomId > 3) {
            throw new IllegalArgumentException("roomId must be between 1 and 3");
        }
        if (sequenceOrder < 0 || utteranceStartMs < 0 || utteranceEndMs < utteranceStartMs) {
            throw new IllegalArgumentException("Invalid transcript segment bounds");
        }
    }
}
