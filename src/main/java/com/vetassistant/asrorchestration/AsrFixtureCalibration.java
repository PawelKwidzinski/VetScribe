package com.vetassistant.asrorchestration;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/** Optional calibration harness; reference transcripts are required for a real recall result. */
public final class AsrFixtureCalibration {
    private final WhisperSidecar sidecar;

    public AsrFixtureCalibration() {
        this(null);
    }

    public AsrFixtureCalibration(WhisperSidecar sidecar) {
        this.sidecar = sidecar;
    }

    public Result evaluate(Path dialogueFixture, Path phantomFixture) {
        if (sidecar == null) {
            throw new IllegalStateException(
                    "Configure a whisper sidecar and a dialogue reference transcript before calibration");
        }
        try {
            Path reference = Path.of(dialogueFixture + ".txt");
            if (!Files.isRegularFile(reference)) {
                throw new IllegalStateException(
                        "Missing dialogue reference transcript: " + reference);
            }
            String expected = Files.readString(reference, StandardCharsets.UTF_8);
            String actual = transcribe(dialogueFixture).text();
            String phantom = transcribe(phantomFixture).text();
            return new Result(wordRecall(expected, actual), phantom.isBlank() ? 0.0 : 1.0);
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    private WhisperHypothesis transcribe(Path wav) throws IOException {
        byte[] pcm = readPcm(wav);
        int durationMs = pcm.length / 2 / 16;
        return sidecar.transcribe(new SpeechSegment(pcm, 0, durationMs));
    }

    private double wordRecall(String expected, String actual) {
        List<String> expectedWords = words(expected);
        if (expectedWords.isEmpty()) {
            return 1.0;
        }
        List<String> actualWords = words(actual);
        long matched = expectedWords.stream().filter(actualWords::contains).count();
        return matched / (double) expectedWords.size();
    }

    private List<String> words(String text) {
        return Arrays.stream(text.toLowerCase(Locale.ROOT).split("[^\\p{L}\\p{N}]+"))
                .filter(word -> !word.isBlank())
                .toList();
    }

    private byte[] readPcm(Path wav) throws IOException {
        byte[] bytes = Files.readAllBytes(wav);
        if (bytes.length < 44
                || !new String(bytes, 0, 4, StandardCharsets.US_ASCII).equals("RIFF")) {
            throw new IOException("Invalid WAV fixture: " + wav);
        }
        ByteBuffer buffer = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN);
        int offset = 12;
        while (offset + 8 <= bytes.length) {
            String id = new String(bytes, offset, 4, StandardCharsets.US_ASCII);
            int size = buffer.getInt(offset + 4);
            int dataOffset = offset + 8;
            if (id.equals("data")) {
                return Arrays.copyOfRange(bytes, dataOffset, dataOffset + size);
            }
            offset = dataOffset + size + (size % 2);
        }
        throw new IOException("WAV data chunk not found: " + wav);
    }

    public record Result(double dialogueWordRecall, double phantomTextRate) {
        public Result {
            if (dialogueWordRecall < 0.0
                    || dialogueWordRecall > 1.0
                    || phantomTextRate < 0.0
                    || phantomTextRate > 1.0) {
                throw new IllegalArgumentException("Calibration metrics must be between 0 and 1");
            }
        }
    }
}
