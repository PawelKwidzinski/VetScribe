package com.vetassistant.asrorchestration;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

class AsrFixtureCalibrationTest {
    @Test
    void shouldValidatePreparedDialogueFixturesWhenAsrSidecarIsConfigured() {
        Path first = Path.of("assets/Gen-Wet_women+men_4_min.wav");
        Path second = Path.of("assets/vetscribe-human-voice.wav");
        Assumptions.assumeTrue(Files.isRegularFile(first) && Files.isRegularFile(second));
        Assumptions.assumeTrue(
                System.getenv().getOrDefault("WHISPER_SERVER_URL", "").contains("fixture"),
                "Real ASR fixture calibration requires an explicitly configured fixture sidecar");

        AsrFixtureCalibration calibration = new AsrFixtureCalibration();
        AsrFixtureCalibration.Result result = calibration.evaluate(first, second);

        assertThat(result.dialogueWordRecall()).isGreaterThanOrEqualTo(0.99);
        assertThat(result.phantomTextRate()).isZero();
    }
}
