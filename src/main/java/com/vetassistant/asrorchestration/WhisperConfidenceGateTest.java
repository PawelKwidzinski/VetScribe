package com.vetassistant.asrorchestration;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class WhisperConfidenceGateTest {
    private final WhisperConfidenceGate gate = new WhisperConfidenceGate();

    @Test
    void shouldUseConfiguredConfidenceThresholds() {
        assertThat(gate.noSpeechProbabilityThreshold()).isEqualTo(0.6f);
        assertThat(gate.logProbabilityThreshold()).isEqualTo(-1.0f);
        assertThat(gate.compressionRatioThreshold()).isEqualTo(2.4f);
    }

    @Test
    void shouldSilentlyRejectNonSpeechAtEachGate() {
        assertThat(gate.accepts(new WhisperHypothesis("bark", 0.61f, -0.2f, 1.0f))).isFalse();
        assertThat(gate.accepts(new WhisperHypothesis("door", 0.1f, -1.01f, 1.0f))).isFalse();
        assertThat(gate.accepts(new WhisperHypothesis("HVAC", 0.1f, -0.2f, 2.41f))).isFalse();
        assertThat(gate.accepts(new WhisperHypothesis("speech", 0.6f, -1.0f, 2.4f))).isTrue();
    }
}
