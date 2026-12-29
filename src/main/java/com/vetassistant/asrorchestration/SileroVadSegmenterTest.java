package com.vetassistant.asrorchestration;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class SileroVadSegmenterTest {
    @Test
    void shouldUseSileroV5FrameAndSegmentationConstants() {
        assertThat(SileroVadSegmenter.FRAME_SAMPLES).isEqualTo(512);
        assertThat(SileroVadSegmenter.FRAME_MS).isEqualTo(32);
        assertThat(SileroVadSegmenter.PRE_ROLL_MS).isEqualTo(250);
        assertThat(SileroVadSegmenter.MIN_SPEECH_MS).isEqualTo(300);
        assertThat(SileroVadSegmenter.SILENCE_FLUSH_MS).isEqualTo(900);
        assertThat(SileroVadSegmenter.MAX_SEGMENT_MS).isEqualTo(10_000);
    }

    @Test
    void shouldApplyPreRollAndDiscardSpeechBelowMinimumDuration() {
        SileroVadSegmenter segmenter = new SileroVadSegmenter(probabilities(40, 10, 20));

        List<SpeechSegment> segments = segmenter.segment(pcmFrames(40), 16_000);

        assertThat(segments).hasSize(1);
        assertThat(segments.getFirst().startMs()).isEqualTo(70);
        assertThat(segments.getFirst().endMs()).isEqualTo(640);

        SileroVadSegmenter shortSpeech = new SileroVadSegmenter(probabilities(20, 5, 10));
        assertThat(shortSpeech.segment(pcmFrames(20), 16_000)).isEmpty();
    }

    @Test
    void shouldFlushOnlyAfterNineHundredMillisecondsOfSilence() {
        SileroVadSegmenter merged =
                new SileroVadSegmenter(probabilities(50, new int[] {2, 12}, new int[] {22, 32}));
        assertThat(merged.segment(pcmFrames(50), 16_000)).hasSize(1);

        SileroVadSegmenter separated =
                new SileroVadSegmenter(probabilities(70, new int[] {2, 12}, new int[] {43, 53}));
        assertThat(separated.segment(pcmFrames(70), 16_000)).hasSize(2);
    }

    @Test
    void shouldSplitSegmentsAtTenSeconds() {
        SileroVadSegmenter segmenter = new SileroVadSegmenter(probabilities(400, 0, 400));

        List<SpeechSegment> segments = segmenter.segment(pcmFrames(400), 16_000);

        assertThat(segments).hasSize(2);
        assertThat(segments)
                .allSatisfy(segment ->
                        assertThat(segment.endMs() - segment.startMs())
                                .isLessThanOrEqualTo(10_000));
    }

    private static VadProbabilitySource probabilities(int frames, int speechStart, int speechEnd) {
        return probabilities(frames, new int[] {speechStart, speechEnd}, new int[0]);
    }

    private static VadProbabilitySource probabilities(
            int frames, int[] firstSpeech, int[] secondSpeech) {
        AtomicInteger index = new AtomicInteger();
        return ignored -> {
            int current = index.getAndIncrement();
            if (current >= frames) {
                return 0.0f;
            }
            if (inRange(current, firstSpeech) || inRange(current, secondSpeech)) {
                return 0.9f;
            }
            return 0.1f;
        };
    }

    private static boolean inRange(int value, int[] range) {
        return range.length == 2 && value >= range[0] && value < range[1];
    }

    private static byte[] pcmFrames(int frames) {
        return new byte[frames * SileroVadSegmenter.FRAME_SAMPLES * 2];
    }
}
