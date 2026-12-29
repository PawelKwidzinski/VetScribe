package com.vetassistant.asrorchestration;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;

class AsrFixtureCalibrationTest {
    @Test
    void shouldValidatePreparedDialogueFixturesWhenAsrSidecarIsConfigured() throws IOException {
        Path first = Path.of("assets/Gen-Wet_women+men_4_min.wav");
        Path second = Path.of("assets/vetscribe-human-voice.wav");
        Assumptions.assumeTrue(Files.isRegularFile(first) && Files.isRegularFile(second));
        Assumptions.assumeTrue(
                Boolean.parseBoolean(
                        System.getenv().getOrDefault("ASR_FIXTURE_CALIBRATION", "false")),
                "Set ASR_FIXTURE_CALIBRATION=true and WHISPER_SERVER_URL to run real calibration");

        RestClient client =
                RestClient.builder()
                        .baseUrl(
                                System.getenv()
                                        .getOrDefault(
                                                "WHISPER_SERVER_URL", "http://127.0.0.1:8081"))
                        .build();
        AsrFixtureCalibration calibration =
                new AsrFixtureCalibration(new WhisperCppSidecar(client, new LexiconRepository()));

        AsrFixtureCalibration.Result result = calibration.evaluate(first, second);

        assertThat(result.dialogueWordRecall()).isGreaterThanOrEqualTo(0.99);
        assertThat(result.phantomTextRate()).isZero();
    }
}
