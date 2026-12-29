package com.vetassistant.audioingest;

/** Validated microphone gain trim in 0.5x steps. */
public record GainTrim(double value) {
    public GainTrim {
        if (value < 1.0 || value > 8.0 || Math.abs(value * 2 - Math.rint(value * 2)) > 0.000001) {
            throw new IllegalArgumentException("Gain must be between 1.0x and 8.0x in 0.5x steps");
        }
    }

    public float apply(float sample) {
        return (float) (sample * value);
    }
}
