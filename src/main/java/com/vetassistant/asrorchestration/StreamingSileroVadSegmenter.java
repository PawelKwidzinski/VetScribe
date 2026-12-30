package com.vetassistant.asrorchestration;

import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/** Stateful Silero VAD segmentation for one continuous room audio stream. */
public final class StreamingSileroVadSegmenter implements AutoCloseable {
    private static final int SAMPLE_RATE = 16_000;
    private static final int FRAME_BYTES = SileroVadSegmenter.FRAME_SAMPLES * 2;
    private static final int PRE_ROLL_SAMPLES =
            SileroVadSegmenter.PRE_ROLL_MS * SAMPLE_RATE / 1_000;
    private static final int MIN_SPEECH_SAMPLES =
            SileroVadSegmenter.MIN_SPEECH_MS * SAMPLE_RATE / 1_000;
    private static final int SILENCE_FLUSH_SAMPLES =
            SileroVadSegmenter.SILENCE_FLUSH_MS * SAMPLE_RATE / 1_000;
    private static final int MAX_SEGMENT_SAMPLES =
            SileroVadSegmenter.MAX_SEGMENT_MS * SAMPLE_RATE / 1_000;
    private static final int LIVE_MAX_SEGMENT_SAMPLES = 3 * SAMPLE_RATE;
    private static final float SPEECH_THRESHOLD = 0.5f;

    private final VadProbabilitySource probabilitySource;
    private final ZeroingByteArrayOutputStream pending = new ZeroingByteArrayOutputStream();
    private final ZeroingByteArrayOutputStream audio = new ZeroingByteArrayOutputStream();

    private long audioStartSample;
    private long receivedSamples;
    private long processedSamples;
    private boolean speaking;
    private long speechEndSample;
    private long speechSamples;
    private long chunkStartSample;
    private long silenceStartSample = -1;

    public StreamingSileroVadSegmenter(VadProbabilitySource probabilitySource) {
        this.probabilitySource = Objects.requireNonNull(probabilitySource, "probabilitySource");
    }

    /** Processes a PCM chunk and returns only utterances finalized by silence or length. */
    public synchronized List<SpeechSegment> segment(byte[] pcm, int sampleRate) {
        return segment(pcm, sampleRate, MAX_SEGMENT_SAMPLES);
    }

    /** Uses shorter live chunks so finalized text appears during an ongoing conversation. */
    public synchronized List<SpeechSegment> segmentLive(byte[] pcm, int sampleRate) {
        return segment(pcm, sampleRate, LIVE_MAX_SEGMENT_SAMPLES);
    }

    private List<SpeechSegment> segment(byte[] pcm, int sampleRate, long maxSegmentSamples) {
        validate(pcm, sampleRate);
        append(pcm);
        List<SpeechSegment> result = new ArrayList<>();
        processFullFrames(result, maxSegmentSamples);
        return List.copyOf(result);
    }

    /** Processes a final chunk, flushes a trailing utterance, and resets this stream. */
    public synchronized List<SpeechSegment> finish(byte[] pcm, int sampleRate) {
        List<SpeechSegment> result = new ArrayList<>(segment(pcm, sampleRate));
        byte[] pendingBytes = pending.toByteArray();
        if (pendingBytes.length > 0) {
            int actualSamples = pendingBytes.length / 2;
            byte[] frame = Arrays.copyOf(pendingBytes, FRAME_BYTES);
            processFrame(frame, actualSamples, result, MAX_SEGMENT_SAMPLES);
            processedSamples = receivedSamples;
            pending.reset();
        }
        if (speaking) {
            emit(result, chunkStartSample, speechEndSample);
            speaking = false;
        }
        resetState();
        return List.copyOf(result);
    }

    private void validate(byte[] pcm, int sampleRate) {
        Objects.requireNonNull(pcm, "pcm");
        if (sampleRate != SAMPLE_RATE || pcm.length % 2 != 0) {
            throw new IllegalArgumentException("Streaming VAD requires 16 kHz mono PCM16");
        }
    }

    private void append(byte[] pcm) {
        audio.write(pcm, 0, pcm.length);
        receivedSamples += pcm.length / 2;
        pending.write(pcm, 0, pcm.length);
    }

    private void processFullFrames(List<SpeechSegment> result, long maxSegmentSamples) {
        byte[] pendingBytes = pending.toByteArray();
        int completeBytes = pendingBytes.length - pendingBytes.length % FRAME_BYTES;
        for (int offset = 0; offset < completeBytes; offset += FRAME_BYTES) {
            processFrame(
                    Arrays.copyOfRange(pendingBytes, offset, offset + FRAME_BYTES),
                    SileroVadSegmenter.FRAME_SAMPLES,
                    result,
                    maxSegmentSamples);
        }
        pending.reset();
        pending.write(pendingBytes, completeBytes, pendingBytes.length - completeBytes);
    }

    private void processFrame(
            byte[] frame, int actualSamples, List<SpeechSegment> result, long maxSegmentSamples) {
        long frameStart = processedSamples;
        long frameEnd = frameStart + actualSamples;
        float probability = probabilitySource.probability(frame);
        processedSamples = frameEnd;

        if (probability >= SPEECH_THRESHOLD) {
            if (!speaking) {
                speaking = true;
                speechSamples = 0;
                chunkStartSample = Math.max(audioStartSample, frameStart - PRE_ROLL_SAMPLES);
            }
            speaking = true;
            speechEndSample = frameEnd;
            speechSamples += actualSamples;
            silenceStartSample = -1;
            emitFullChunks(result, maxSegmentSamples);
        } else if (speaking) {
            if (silenceStartSample < 0) {
                silenceStartSample = frameStart;
            }
            if (frameEnd - speechEndSample >= SILENCE_FLUSH_SAMPLES) {
                emit(result, chunkStartSample, speechEndSample);
                speaking = false;
                speechSamples = 0;
                silenceStartSample = -1;
                pruneIdleAudio();
            }
        } else {
            pruneIdleAudio();
        }
    }

    private void emitFullChunks(List<SpeechSegment> result, long maxSegmentSamples) {
        while (speechEndSample - chunkStartSample >= maxSegmentSamples) {
            long chunkEnd = chunkStartSample + maxSegmentSamples;
            emit(result, chunkStartSample, chunkEnd);
            chunkStartSample = chunkEnd;
            pruneBefore(chunkStartSample);
        }
    }

    private void emit(List<SpeechSegment> result, long startSample, long endSample) {
        if (speechSamples < MIN_SPEECH_SAMPLES || endSample <= startSample) {
            return;
        }
        for (long chunkStart = startSample;
                chunkStart < endSample;
                chunkStart += MAX_SEGMENT_SAMPLES) {
            long chunkEnd = Math.min(endSample, chunkStart + MAX_SEGMENT_SAMPLES);
            result.add(
                    new SpeechSegment(
                            slice(chunkStart, chunkEnd),
                            Math.toIntExact(chunkStart * 1_000 / SAMPLE_RATE),
                            Math.toIntExact(chunkEnd * 1_000 / SAMPLE_RATE)));
        }
    }

    private byte[] slice(long startSample, long endSample) {
        byte[] current = audio.toByteArray();
        int from = Math.toIntExact((startSample - audioStartSample) * 2);
        int to = Math.toIntExact((endSample - audioStartSample) * 2);
        if (from < 0 || to > current.length || from > to) {
            throw new IllegalStateException("VAD audio buffer does not contain the speech segment");
        }
        return Arrays.copyOfRange(current, from, to);
    }

    private void pruneIdleAudio() {
        pruneBefore(processedSamples - PRE_ROLL_SAMPLES);
    }

    private void pruneBefore(long sample) {
        long target = Math.max(audioStartSample, Math.min(sample, receivedSamples));
        int discardBytes = Math.toIntExact((target - audioStartSample) * 2);
        if (discardBytes <= 0) {
            return;
        }
        byte[] current = audio.toByteArray();
        audio.reset();
        audio.write(current, discardBytes, current.length - discardBytes);
        audioStartSample = target;
    }

    private void resetState() {
        pending.zero();
        audio.zero();
        audioStartSample = 0;
        receivedSamples = 0;
        processedSamples = 0;
        speaking = false;
        speechEndSample = 0;
        speechSamples = 0;
        chunkStartSample = 0;
        silenceStartSample = -1;
        probabilitySource.reset();
    }

    @Override
    public synchronized void close() {
        resetState();
        if (probabilitySource instanceof AutoCloseable closeable) {
            try {
                closeable.close();
            } catch (Exception exception) {
                throw new IllegalStateException("Could not close Silero VAD source", exception);
            }
        }
    }

    private static final class ZeroingByteArrayOutputStream extends ByteArrayOutputStream {
        private void zero() {
            Arrays.fill(buf, (byte) 0);
            reset();
        }
    }
}
