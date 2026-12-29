package com.vetassistant.audioingest;

import java.util.ArrayList;
import java.util.List;

/** Transient room-noise calibrator; samples are never persisted or transmitted. */
public class RoomNoiseCalibrator {
    public static final int SAMPLE_SECONDS = 10;
    public static final float MIN_FLOOR_RMS = 6.0f;
    public static final float MAX_FLOOR_RMS = 40.0f;
    public static final double ACTIVITY_MARGIN = 2.0;
    public static final int HYSTERESIS_MS = 400;

    private final List<Float> samples = new ArrayList<>();
    private boolean released;

    public void addSample(float rms) {
        if (released) {
            throw new IllegalStateException("Calibrator is released");
        }
        if (rms < 0) {
            throw new IllegalArgumentException("RMS must not be negative");
        }
        samples.add(rms);
    }

    public RoomNoiseCalibration calibrate() {
        if (samples.isEmpty()) {
            throw new IllegalStateException("No calibration samples");
        }
        double average = samples.stream().mapToDouble(Float::doubleValue).average().orElseThrow();
        float floor = (float) Math.max(MIN_FLOOR_RMS, Math.min(MAX_FLOOR_RMS, average));
        return new RoomNoiseCalibration(floor, ACTIVITY_MARGIN, HYSTERESIS_MS);
    }

    public RoomNoiseCalibration manualOverride(float floorRms) {
        if (floorRms < MIN_FLOOR_RMS || floorRms > MAX_FLOOR_RMS) {
            throw new IllegalArgumentException("Manual floor is outside conservative bounds");
        }
        samples.clear();
        return new RoomNoiseCalibration(floorRms, ACTIVITY_MARGIN, HYSTERESIS_MS);
    }

    public int sampleCount() {
        return samples.size();
    }

    public boolean isReleased() {
        return released;
    }

    public void close() {
        samples.clear();
        released = true;
    }
}
