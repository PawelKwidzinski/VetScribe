package com.vetassistant.audioingest;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class RoomNoiseCalibratorTest {
    @Test
    void shouldCalibrateInTransientRamAndReleaseOnClose() {
        // AC-2: calibration uses the required constants and releases transient samples.
        RoomNoiseCalibrator calibrator = new RoomNoiseCalibrator();
        calibrator.addSample(10.0f);
        calibrator.addSample(20.0f);
        calibrator.addSample(30.0f);

        RoomNoiseCalibration result = calibrator.calibrate();
        assertThat(result.floorRms()).isEqualTo(20.0f);
        assertThat(result.activityMargin()).isEqualTo(2.0);
        assertThat(result.hysteresisMs()).isEqualTo(400);
        assertThat(calibrator.sampleCount()).isEqualTo(3);
        calibrator.close();
        assertThat(calibrator.sampleCount()).isZero();
        assertThat(calibrator.isReleased()).isTrue();
    }

    @Test
    void shouldSupportManualOverrideWithoutPersistence() {
        // AC-2/AC-3: manual override is transient and uses the same conservative bounds.
        RoomNoiseCalibrator calibrator = new RoomNoiseCalibrator();
        RoomNoiseCalibration result = calibrator.manualOverride(18.0f);
        assertThat(result.floorRms()).isEqualTo(18.0f);
        assertThat(calibrator.sampleCount()).isZero();
        assertThat(RoomNoiseCalibrator.SAMPLE_SECONDS).isEqualTo(10);
        assertThat(RoomNoiseCalibrator.MIN_FLOOR_RMS).isEqualTo(6.0f);
        assertThat(RoomNoiseCalibrator.MAX_FLOOR_RMS).isEqualTo(40.0f);
    }
}
