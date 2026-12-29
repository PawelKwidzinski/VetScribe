package com.vetassistant.asrorchestration;

import java.util.Objects;

/** Raw whisper hypothesis and the metrics used by the confidence gate. */
public record WhisperHypothesis(
        String text, float noSpeechProbability, float logProbability, float compressionRatio) {
    public WhisperHypothesis {
        Objects.requireNonNull(text, "text");
    }
}
