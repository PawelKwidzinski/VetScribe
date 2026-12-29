package com.vetassistant.asrorchestration;

import java.util.Objects;

/** Deterministic energy and spectral-flux fallback when the ONNX model is unavailable. */
public final class SpectralVadProbabilitySource implements VadProbabilitySource {
    private static final int FRAME_SAMPLES = 512;

    @Override
    public float probability(byte[] framePcm16) {
        Objects.requireNonNull(framePcm16, "framePcm16");
        if (framePcm16.length != FRAME_SAMPLES * 2) {
            throw new IllegalArgumentException("Spectral fallback requires one 512-sample frame");
        }
        float[] samples = new float[FRAME_SAMPLES];
        double squareSum = 0.0;
        for (int i = 0; i < samples.length; i++) {
            int low = framePcm16[i * 2] & 0xff;
            int high = framePcm16[i * 2 + 1] & 0xff;
            short value = (short) ((high << 8) | low);
            samples[i] = value / 32768.0f;
            squareSum += samples[i] * samples[i];
        }
        double rms = Math.sqrt(squareSum / samples.length);
        if (rms < 0.002) {
            return 0.05f;
        }
        double flux = spectralFlux(samples);
        return (float) Math.min(1.0, rms * 8.0 + flux * 0.25);
    }

    private double spectralFlux(float[] samples) {
        double previousMagnitude = 0.0;
        double flux = 0.0;
        int bins = 32;
        for (int bin = 1; bin <= bins; bin++) {
            double real = 0.0;
            double imaginary = 0.0;
            for (int n = 0; n < samples.length; n++) {
                double angle = -2.0 * Math.PI * bin * n / samples.length;
                real += samples[n] * Math.cos(angle);
                imaginary += samples[n] * Math.sin(angle);
            }
            double magnitude = Math.sqrt(real * real + imaginary * imaginary) / samples.length;
            flux += Math.abs(magnitude - previousMagnitude);
            previousMagnitude = magnitude;
        }
        return flux / bins;
    }
}
