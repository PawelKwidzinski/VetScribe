package com.vetassistant.asrorchestration;

/** Produces a speech probability for one 32 ms PCM16 frame. */
@FunctionalInterface
public interface VadProbabilitySource {
    float probability(byte[] framePcm16);

    default void reset() {
        // Stateless sources have nothing to reset.
    }
}
