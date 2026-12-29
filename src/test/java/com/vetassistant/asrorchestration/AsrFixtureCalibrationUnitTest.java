package com.vetassistant.asrorchestration;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import javax.sound.sampled.AudioFileFormat;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class AsrFixtureCalibrationUnitTest {
    @TempDir Path tempDir;

    @Test
    void shouldCalculateRecallWithRepeatedWords() throws IOException {
        Path dialogue = wav("dialogue.wav", 24_000, 2_400);
        Path phantom = wav("phantom.wav", 16_000, 1_600);
        Files.writeString(Path.of(dialogue + ".txt"), "Puls puls");
        List<SpeechSegment> segments = new ArrayList<>();
        AsrFixtureCalibration calibration =
                new AsrFixtureCalibration(segment -> {
                    segments.add(segment);
                    return new WhisperHypothesis("Puls", 0.1f, -0.2f, 1.1f);
                });

        AsrFixtureCalibration.Result result = calibration.evaluate(dialogue, phantom);

        assertThat(result.dialogueWordRecall()).isEqualTo(0.5);
        assertThat(result.phantomTextRate()).isEqualTo(1.0);
    }

    @Test
    void shouldResampleFixtureTo16KhzPcm16() throws IOException {
        Path dialogue = wav("dialogue.wav", 24_000, 2_400);
        Path phantom = wav("phantom.wav", 16_000, 1_600);
        Files.writeString(Path.of(dialogue + ".txt"), "Puls");
        List<SpeechSegment> segments = new ArrayList<>();
        AsrFixtureCalibration calibration =
                new AsrFixtureCalibration(segment -> {
                    segments.add(segment);
                    return new WhisperHypothesis(
                            segments.size() == 1 ? "Puls" : "", 0.1f, -0.2f, 1.1f);
                });

        AsrFixtureCalibration.Result result = calibration.evaluate(dialogue, phantom);

        assertThat(result.dialogueWordRecall()).isEqualTo(1.0);
        assertThat(result.phantomTextRate()).isZero();
        assertThat(segments.getFirst().durationMs()).isEqualTo(100);
        assertThat(segments.getFirst().pcm()).hasSize(3_200);
    }

    @Test
    void shouldSkipSilentFixtureBeforeInference() throws IOException {
        Path dialogue = wav("dialogue.wav", 16_000, 1_600);
        Path phantom = silentWav("phantom.wav", 1_600);
        Files.writeString(Path.of(dialogue + ".txt"), "Puls");
        AtomicInteger calls = new AtomicInteger();
        AsrFixtureCalibration calibration =
                new AsrFixtureCalibration(segment -> {
                    calls.incrementAndGet();
                    return new WhisperHypothesis("Puls", 0.1f, -0.2f, 1.1f);
                });

        AsrFixtureCalibration.Result result = calibration.evaluate(dialogue, phantom);

        assertThat(result.dialogueWordRecall()).isEqualTo(1.0);
        assertThat(result.phantomTextRate()).isZero();
        assertThat(calls).hasValue(1);
    }

    @Test
    void shouldApplyAsrCorrectionsWithoutReplacingInsideWords() throws IOException {
        Path dialogue = wav("dialogue.wav", 16_000, 1_600);
        Path phantom = wav("phantom.wav", 16_000, 1_600);
        Files.writeString(Path.of(dialogue + ".txt"), "mocno mocz");
        AtomicInteger calls = new AtomicInteger();
        AsrFixtureCalibration calibration =
                new AsrFixtureCalibration(segment -> {
                    if (calls.getAndIncrement() == 0) {
                        return new WhisperHypothesis("mocno moc", 0.1f, -0.2f, 1.1f);
                    }
                    return new WhisperHypothesis("", 0.1f, -0.2f, 1.1f);
                });

        AsrFixtureCalibration.Result result = calibration.evaluate(dialogue, phantom);

        assertThat(result.dialogueWordRecall()).isEqualTo(1.0);
        assertThat(result.phantomTextRate()).isZero();
    }

    @Test
    void shouldNormalizeReferenceAndHypothesisConsistently() throws IOException {
        Path dialogue = wav("dialogue.wav", 16_000, 1_600);
        Path phantom = wav("phantom.wav", 16_000, 1_600);
        Files.writeString(Path.of(dialogue + ".txt"), "wenter");
        AtomicInteger calls = new AtomicInteger();
        AsrFixtureCalibration calibration =
                new AsrFixtureCalibration(segment -> {
                    if (calls.getAndIncrement() == 0) {
                        return new WhisperHypothesis("wenter", 0.1f, -0.2f, 1.1f);
                    }
                    return new WhisperHypothesis("", 0.1f, -0.2f, 1.1f);
                });

        AsrFixtureCalibration.Result result = calibration.evaluate(dialogue, phantom);

        assertThat(result.dialogueWordRecall()).isEqualTo(1.0);
        assertThat(result.phantomTextRate()).isZero();
    }

    private Path silentWav(String name, int frames) throws IOException {
        byte[] pcm = new byte[frames * 2];
        AudioFormat format = new AudioFormat(16_000, 16, 1, true, false);
        Path path = tempDir.resolve(name);
        try (AudioInputStream input =
                new AudioInputStream(new ByteArrayInputStream(pcm), format, frames)) {
            AudioSystem.write(input, AudioFileFormat.Type.WAVE, path.toFile());
        }
        return path;
    }

    private Path wav(String name, int sampleRate, int frames) throws IOException {
        byte[] pcm = new byte[frames * 2];
        for (int frame = 0; frame < frames; frame++) {
            short sample = (short) (frame % 200);
            pcm[frame * 2] = (byte) (sample & 0xFF);
            pcm[frame * 2 + 1] = (byte) ((sample >> 8) & 0xFF);
        }
        AudioFormat format = new AudioFormat(sampleRate, 16, 1, true, false);
        Path path = tempDir.resolve(name);
        try (AudioInputStream input =
                new AudioInputStream(new ByteArrayInputStream(pcm), format, frames)) {
            AudioSystem.write(input, AudioFileFormat.Type.WAVE, path.toFile());
        }
        return path;
    }
}
