package com.vetassistant.asrorchestration;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class StreamingSileroVadSegmenterTest {
    @Test
    void shouldFinalizeSpeechAcrossSmallPcmChunks() {
        AtomicInteger frame = new AtomicInteger();
        StreamingSileroVadSegmenter segmenter =
                new StreamingSileroVadSegmenter(ignored -> {
                    int current = frame.getAndIncrement();
                    return current >= 5 && current < 17 ? 0.9f : 0.1f;
                });
        List<SpeechSegment> result = new ArrayList<>();
        byte[] pcm = pcmFrames(50);
        for (int offset = 0; offset < pcm.length; offset += 300) {
            result.addAll(
                    segmenter.segment(
                            java.util.Arrays.copyOfRange(
                                    pcm, offset, Math.min(offset + 300, pcm.length)),
                            16_000));
        }

        assertThat(result).hasSize(1);
        assertThat(result.getFirst().startMs()).isZero();
        assertThat(result.getFirst().endMs()).isEqualTo(544);
        assertThat(result.getFirst().pcm()).hasSize(17_408);
    }

    @Test
    void shouldFlushTrailingSpeechWhenRecordingFinishes() {
        AtomicInteger frame = new AtomicInteger();
        StreamingSileroVadSegmenter segmenter =
                new StreamingSileroVadSegmenter(
                        ignored -> frame.getAndIncrement() < 12 ? 0.9f : 0.1f);

        assertThat(segmenter.segment(pcmFrames(12), 16_000)).isEmpty();
        List<SpeechSegment> result = segmenter.finish(new byte[0], 16_000);

        assertThat(result).hasSize(1);
        assertThat(result.getFirst().endMs()).isEqualTo(384);
    }

    @Test
    void shouldSplitLongSpeechAtTenSeconds() {
        StreamingSileroVadSegmenter segmenter = new StreamingSileroVadSegmenter(ignored -> 0.9f);

        List<SpeechSegment> result = new ArrayList<>(segmenter.segment(pcmFrames(400), 16_000));
        result.addAll(segmenter.finish(new byte[0], 16_000));

        assertThat(result).hasSize(2);
        assertThat(result)
                .allSatisfy(segment ->
                        assertThat(segment.endMs() - segment.startMs())
                                .isLessThanOrEqualTo(10_000));
        assertThat(result.get(0).startMs()).isZero();
        assertThat(result.get(1).startMs()).isEqualTo(10_000);
    }

    @Test
    void shouldEmitLiveChunksDuringContinuousSpeech() {
        StreamingSileroVadSegmenter segmenter = new StreamingSileroVadSegmenter(ignored -> 0.9f);

        List<SpeechSegment> live = segmenter.segmentLive(pcmFrames(200), 16_000);

        assertThat(live).hasSize(2);
        assertThat(live.get(0).endMs()).isEqualTo(3_000);
        assertThat(live.get(1).startMs()).isEqualTo(3_000);
        assertThat(live.get(1).endMs()).isEqualTo(6_000);
        assertThat(segmenter.finish(new byte[0], 16_000)).hasSize(1);
    }

    private static byte[] pcmFrames(int frames) {
        return new byte[frames * SileroVadSegmenter.FRAME_SAMPLES * 2];
    }
}
