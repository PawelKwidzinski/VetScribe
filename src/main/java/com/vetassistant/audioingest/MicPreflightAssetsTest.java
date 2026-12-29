package com.vetassistant.audioingest;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class MicPreflightAssetsTest {
    @Test
    void shouldProvideBrowserGainAndTransientCalibrationControls() throws Exception {
        // AC-1/AC-2/AC-3: browser code persists only gain and keeps calibration transient.
        String javascript =
                Files.readString(Path.of("src/main/resources/static/js/audio-preflight.js"));
        assertThat(javascript)
                .contains("skryba.micGain")
                .contains("1.0")
                .contains("8.0")
                .contains("0.5")
                .contains("4.0")
                .contains("sampleSeconds: 10")
                .contains("minFloorRms: 6")
                .contains("maxFloorRms: 40")
                .contains("activityMargin: 2.0")
                .contains("hysteresisMs: 400")
                .contains("getFloatTimeDomainData")
                .contains("context.close()")
                .doesNotContain("calibrationData");
        String template = Files.readString(Path.of("src/main/jte/rooms/room.jte"));
        assertThat(template)
                .contains("audio-preflight.js")
                .contains("type=\"range\"")
                .contains("min=\"1\"")
                .contains("max=\"8\"")
                .contains("step=\"0.5\"");
    }
}
