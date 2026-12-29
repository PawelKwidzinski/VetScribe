package com.vetassistant.asrorchestration;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.sound.sampled.AudioFileFormat;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.web.client.RestClient;

class AsrFixtureCalibrationTest {
    @TempDir Path tempDir;

    @Test
    void shouldValidatePreparedDialogueFixturesWhenAsrSidecarIsConfigured() throws IOException {
        Path first = Path.of("assets/Gen-Wet_women+men_4_min.wav");
        Path second = Path.of("assets/vetscribe-human-voice.wav");
        Path phantom = silentWav(tempDir.resolve("phantom.wav"));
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

        AsrFixtureCalibration.Result firstResult = calibration.evaluate(first, phantom);
        AsrFixtureCalibration.Result secondResult = calibration.evaluate(second, phantom);

        assertThat(firstResult.dialogueWordRecall()).isGreaterThanOrEqualTo(0.99);
        assertThat(secondResult.dialogueWordRecall()).isGreaterThanOrEqualTo(0.99);
        assertThat(firstResult.phantomTextRate()).isZero();
        assertThat(secondResult.phantomTextRate()).isZero();
    }

    private Path silentWav(Path path) throws IOException {
        byte[] pcm = new byte[16_000 * 2];
        AudioFormat format = new AudioFormat(16_000, 16, 1, true, false);
        try (AudioInputStream input =
                new AudioInputStream(new ByteArrayInputStream(pcm), format, pcm.length / 2)) {
            AudioSystem.write(input, AudioFileFormat.Type.WAVE, path.toFile());
        }
        return path;
    }
}
