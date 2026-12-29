package com.vetassistant.asrorchestration;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Optional calibration harness; reference transcripts are required for a real recall result. */
public final class AsrFixtureCalibration {
    private static final int TARGET_SAMPLE_RATE = 16_000;
    private static final double SILENCE_RMS_THRESHOLD = 0.002;
    private static final Pattern WORD = Pattern.compile("[\\p{L}\\p{N}]+(?:[,.]\\p{N}+)?");

    private final WhisperSidecar sidecar;
    private final WhisperConfidenceGate confidenceGate = new WhisperConfidenceGate();
    private final AsrTextNormalizer normalizer;

    public AsrFixtureCalibration() {
        this(null);
    }

    public AsrFixtureCalibration(WhisperSidecar sidecar) {
        this.sidecar = sidecar;
        this.normalizer = sidecar == null ? null : createNormalizer();
    }

    private static AsrTextNormalizer createNormalizer() {
        try {
            return new AsrTextNormalizer(new LexiconRepository());
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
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
            String expected = normalize(Files.readString(reference, StandardCharsets.UTF_8));
            String actual = acceptedText(transcribe(dialogueFixture));
            String phantom = acceptedText(transcribe(phantomFixture));
            return new Result(wordRecall(expected, actual), phantom.isBlank() ? 0.0 : 1.0);
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    private WhisperHypothesis transcribe(Path wav) throws IOException {
        WavData wavData = readWav(wav);
        byte[] pcm = toPcm16(wavData);
        if (isSilent(pcm)) {
            return new WhisperHypothesis("", 1.0f, Float.NaN, 0.0f);
        }
        int durationMs = (int) Math.round((pcm.length / 2.0) * 1000.0 / TARGET_SAMPLE_RATE);
        WhisperHypothesis hypothesis = sidecar.transcribe(new SpeechSegment(pcm, 0, durationMs));
        if (!confidenceGate.accepts(hypothesis)) {
            return new WhisperHypothesis(
                    "",
                    hypothesis.noSpeechProbability(),
                    hypothesis.logProbability(),
                    hypothesis.compressionRatio());
        }
        return hypothesis;
    }

    private String acceptedText(WhisperHypothesis hypothesis) {
        return normalize(hypothesis.text());
    }

    private String normalize(String text) {
        return normalizer == null ? text : normalizer.normalize(text);
    }

    private boolean isSilent(byte[] pcm) {
        if (pcm.length == 0) {
            return true;
        }
        double squareSum = 0.0;
        for (int index = 0; index < pcm.length; index += 2) {
            short sample = (short) ((pcm[index] & 0xFF) | (pcm[index + 1] << 8));
            double normalized = sample / 32768.0;
            squareSum += normalized * normalized;
        }
        double rms = Math.sqrt(squareSum / (pcm.length / 2));
        return rms < SILENCE_RMS_THRESHOLD;
    }

    private WavData readWav(Path path) throws IOException {
        byte[] bytes = Files.readAllBytes(path);
        if (bytes.length < 12
                || !new String(bytes, 0, 4, StandardCharsets.US_ASCII).equals("RIFF")
                || !new String(bytes, 8, 4, StandardCharsets.US_ASCII).equals("WAVE")) {
            throw new IOException("Invalid WAV fixture: " + path);
        }

        ByteBuffer buffer = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN);
        int offset = 12;
        Integer sampleRate = null;
        Integer channels = null;
        Integer bitsPerSample = null;
        byte[] data = null;
        while (offset + 8 <= bytes.length) {
            String id = new String(bytes, offset, 4, StandardCharsets.US_ASCII);
            int size = buffer.getInt(offset + 4);
            int dataOffset = offset + 8;
            if (size < 0 || dataOffset + size > bytes.length) {
                throw new IOException("Invalid WAV chunk in fixture: " + path);
            }
            if (id.equals("fmt ")) {
                if (size < 16) {
                    throw new IOException("Missing WAV format chunk: " + path);
                }
                int audioFormat = buffer.getShort(dataOffset) & 0xFFFF;
                channels = buffer.getShort(dataOffset + 2) & 0xFFFF;
                sampleRate = buffer.getInt(dataOffset + 4);
                bitsPerSample = buffer.getShort(dataOffset + 14) & 0xFFFF;
                if (audioFormat != 1) {
                    throw new IOException("Only PCM WAV fixtures are supported: " + path);
                }
            } else if (id.equals("data")) {
                data = Arrays.copyOfRange(bytes, dataOffset, dataOffset + size);
            }
            offset = dataOffset + size + (size % 2);
        }

        if (sampleRate == null || channels == null || bitsPerSample == null || data == null) {
            throw new IOException("WAV format or data chunk not found: " + path);
        }
        if (sampleRate <= 0 || channels <= 0 || bitsPerSample != 16) {
            throw new IOException("Expected 16-bit PCM WAV fixture: " + path);
        }
        return new WavData(data, sampleRate, channels);
    }

    private byte[] toPcm16(WavData wav) {
        int bytesPerFrame = wav.channels() * 2;
        int frames = wav.data().length / bytesPerFrame;
        if (frames == 0) {
            return new byte[0];
        }

        double[] mono = new double[frames];
        for (int frame = 0; frame < frames; frame++) {
            double sum = 0;
            for (int channel = 0; channel < wav.channels(); channel++) {
                int index = (frame * wav.channels() + channel) * 2;
                short sample = (short) ((wav.data()[index] & 0xFF) | (wav.data()[index + 1] << 8));
                sum += sample / 32768.0;
            }
            mono[frame] = sum / wav.channels();
        }

        int outputFrames =
                (int) Math.round(frames * (double) TARGET_SAMPLE_RATE / wav.sampleRate());
        byte[] output = new byte[outputFrames * 2];
        for (int frame = 0; frame < outputFrames; frame++) {
            double position = frame * (double) wav.sampleRate() / TARGET_SAMPLE_RATE;
            int left = Math.min((int) Math.floor(position), frames - 1);
            int right = Math.min(left + 1, frames - 1);
            double fraction = position - Math.floor(position);
            double sample = mono[left] * (1.0 - fraction) + mono[right] * fraction;
            sample = Math.max(-1.0, Math.min(1.0, sample));
            short value = (short) Math.round(sample * 32767);
            output[frame * 2] = (byte) (value & 0xFF);
            output[frame * 2 + 1] = (byte) ((value >> 8) & 0xFF);
        }
        return output;
    }

    private double wordRecall(String expected, String actual) {
        List<String> expectedWords = words(expected);
        if (expectedWords.isEmpty()) {
            return 1.0;
        }
        List<String> actualWords = words(actual);
        int[] previous = new int[actualWords.size() + 1];
        for (String expectedWord : expectedWords) {
            int[] current = new int[actualWords.size() + 1];
            for (int column = 1; column <= actualWords.size(); column++) {
                if (expectedWord.equals(actualWords.get(column - 1))) {
                    current[column] = previous[column - 1] + 1;
                } else {
                    current[column] = Math.max(previous[column], current[column - 1]);
                }
            }
            previous = current;
        }
        return previous[actualWords.size()] / (double) expectedWords.size();
    }

    private List<String> words(String text) {
        Matcher matcher = WORD.matcher(text.toLowerCase(Locale.ROOT));
        List<String> words = new ArrayList<>();
        while (matcher.find()) {
            words.add(matcher.group());
        }
        return words;
    }

    private record WavData(byte[] data, int sampleRate, int channels) {}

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
