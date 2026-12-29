package com.vetassistant.asrorchestration;

import java.nio.file.Files;
import java.nio.file.Path;

/** Selects the prepared Silero model or the explicit spectral fallback. */
public final class VadProbabilitySourceProvider {
    private final String modelPath;
    private final boolean spectralFallback;

    public VadProbabilitySourceProvider(String modelPath, boolean spectralFallback) {
        this.modelPath = modelPath;
        this.spectralFallback = spectralFallback;
    }

    public VadProbabilitySource get() {
        if (Files.isRegularFile(Path.of(modelPath))) {
            return new OnnxSileroVadProbabilitySource(modelPath);
        }
        if (spectralFallback) {
            return new SpectralVadProbabilitySource();
        }
        throw new IllegalStateException("Silero VAD model not found: " + modelPath);
    }
}
