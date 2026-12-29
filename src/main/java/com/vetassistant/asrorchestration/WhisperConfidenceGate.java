package com.vetassistant.asrorchestration;

/** Silent Whisper confidence gates for non-speech hypotheses. */
public final class WhisperConfidenceGate {
    public static final float NO_SPEECH_PROBABILITY_THRESHOLD = 0.6f;
    public static final float LOG_PROBABILITY_THRESHOLD = -1.0f;
    public static final float COMPRESSION_RATIO_THRESHOLD = 2.4f;

    public boolean accepts(WhisperHypothesis hypothesis) {
        return hypothesis.noSpeechProbability() <= NO_SPEECH_PROBABILITY_THRESHOLD
                && hypothesis.logProbability() >= LOG_PROBABILITY_THRESHOLD
                && hypothesis.compressionRatio() <= COMPRESSION_RATIO_THRESHOLD;
    }

    public float noSpeechProbabilityThreshold() {
        return NO_SPEECH_PROBABILITY_THRESHOLD;
    }

    public float logProbabilityThreshold() {
        return LOG_PROBABILITY_THRESHOLD;
    }

    public float compressionRatioThreshold() {
        return COMPRESSION_RATIO_THRESHOLD;
    }
}
