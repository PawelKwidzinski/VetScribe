package com.vetassistant.asrorchestration;

import java.util.Objects;
import java.util.UUID;

/** One bounded ASR inference request. */
public record AsrRequest(UUID sessionId, int roomId, SpeechSegment segment, InferenceKind kind) {
    public AsrRequest {
        Objects.requireNonNull(sessionId, "sessionId");
        Objects.requireNonNull(segment, "segment");
        Objects.requireNonNull(kind, "kind");
        if (roomId < 1 || roomId > 3) {
            throw new IllegalArgumentException("roomId must be between 1 and 3");
        }
    }
}
