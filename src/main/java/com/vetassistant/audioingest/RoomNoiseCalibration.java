package com.vetassistant.audioingest;

/** Transient room-noise calibration result. */
public record RoomNoiseCalibration(float floorRms, double activityMargin, int hysteresisMs) {
    public RoomNoiseCalibration {
        if (floorRms < 0 || activityMargin < 0 || hysteresisMs < 0) {
            throw new IllegalArgumentException("Calibration values must not be negative");
        }
    }
}
