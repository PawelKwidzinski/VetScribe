package com.vetassistant.asrorchestration;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/** Silero VAD v5 utterance segmentation with explicit timing boundaries. */
public final class SileroVadSegmenter implements VadSegmenter {
    public static final int FRAME_SAMPLES = 512;
    public static final int FRAME_MS = 32;
    public static final int PRE_ROLL_MS = 250;
    public static final int MIN_SPEECH_MS = 300;
    public static final int SILENCE_FLUSH_MS = 900;
    public static final int MAX_SEGMENT_MS = 10_000;
    private static final float SPEECH_THRESHOLD = 0.5f;

    private final VadProbabilitySource probabilitySource;

    public SileroVadSegmenter(VadProbabilitySource probabilitySource) {
        this.probabilitySource = Objects.requireNonNull(probabilitySource, "probabilitySource");
    }

    @Override
    public List<SpeechSegment> segment(byte[] pcm, int sampleRate) {
        Objects.requireNonNull(pcm, "pcm");
        if (sampleRate != 16_000 || pcm.length % 2 != 0) {
            throw new IllegalArgumentException("Silero VAD requires 16 kHz mono PCM16");
        }
        if (pcm.length == 0) {
            return List.of();
        }

        probabilitySource.reset();
        List<Frame> frames = readFrames(pcm);
        List<SpeechRun> runs = mergeSpeechRuns(speechRuns(frames), sampleRate);
        List<SpeechSegment> result = new ArrayList<>();
        int totalSamples = pcm.length / 2;
        for (SpeechRun run : runs) {
            int speechDurationMs = run.speechSamples() * 1000 / sampleRate;
            if (speechDurationMs < MIN_SPEECH_MS) {
                continue;
            }
            int startMs = Math.max(0, run.startSample() * 1000 / sampleRate - PRE_ROLL_MS);
            int endMs =
                    Math.min(totalSamples * 1000 / sampleRate, run.endSample() * 1000 / sampleRate);
            for (int chunkStart = startMs; chunkStart < endMs; chunkStart += MAX_SEGMENT_MS) {
                int chunkEnd = Math.min(endMs, chunkStart + MAX_SEGMENT_MS);
                result.add(slice(pcm, sampleRate, chunkStart, chunkEnd));
            }
        }
        return List.copyOf(result);
    }

    private List<Frame> readFrames(byte[] pcm) {
        List<Frame> frames = new ArrayList<>();
        int totalSamples = pcm.length / 2;
        for (int start = 0; start < totalSamples; start += FRAME_SAMPLES) {
            int length = Math.min(FRAME_SAMPLES, totalSamples - start);
            byte[] frame = new byte[FRAME_SAMPLES * 2];
            System.arraycopy(pcm, start * 2, frame, 0, length * 2);
            float probability = probabilitySource.probability(frame);
            frames.add(new Frame(start, start + length, probability));
        }
        return frames;
    }

    private List<SpeechRun> speechRuns(List<Frame> frames) {
        List<SpeechRun> runs = new ArrayList<>();
        int index = 0;
        while (index < frames.size()) {
            Frame frame = frames.get(index);
            if (frame.probability() < SPEECH_THRESHOLD) {
                index++;
                continue;
            }
            int start = frame.startSample();
            int end = frame.endSample();
            int speechSamples = frame.endSample() - frame.startSample();
            index++;
            while (index < frames.size() && frames.get(index).probability() >= SPEECH_THRESHOLD) {
                Frame speech = frames.get(index++);
                end = speech.endSample();
                speechSamples += speech.endSample() - speech.startSample();
            }
            runs.add(new SpeechRun(start, end, speechSamples));
        }
        return runs;
    }

    private List<SpeechRun> mergeSpeechRuns(List<SpeechRun> runs, int sampleRate) {
        List<SpeechRun> merged = new ArrayList<>();
        for (SpeechRun run : runs) {
            if (!merged.isEmpty()) {
                SpeechRun previous = merged.getLast();
                int silenceMs = (run.startSample() - previous.endSample()) * 1000 / sampleRate;
                if (silenceMs < SILENCE_FLUSH_MS) {
                    merged.set(
                            merged.size() - 1,
                            new SpeechRun(
                                    previous.startSample(),
                                    run.endSample(),
                                    previous.speechSamples() + run.speechSamples()));
                    continue;
                }
            }
            merged.add(run);
        }
        return merged;
    }

    private SpeechSegment slice(byte[] pcm, int sampleRate, int startMs, int endMs) {
        int fromSample = Math.min(pcm.length / 2, startMs * sampleRate / 1000);
        int toSample = Math.min(pcm.length / 2, endMs * sampleRate / 1000);
        return new SpeechSegment(
                Arrays.copyOfRange(pcm, fromSample * 2, toSample * 2), startMs, endMs);
    }

    private record Frame(int startSample, int endSample, float probability) {}

    private record SpeechRun(int startSample, int endSample, int speechSamples) {}
}
