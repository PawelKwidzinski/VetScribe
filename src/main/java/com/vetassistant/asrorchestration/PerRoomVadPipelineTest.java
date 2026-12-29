package com.vetassistant.asrorchestration;

import static org.assertj.core.api.Assertions.assertThat;

import com.vetassistant.session.rooms.RoomAudioRingBuffer;
import com.vetassistant.session.rooms.RoomAudioRingBufferRegistry;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;

class PerRoomVadPipelineTest {
    @Test
    void shouldDrainOnlyTheRequestedRoomQueue() {
        RoomAudioRingBufferRegistry registry = new RoomAudioRingBufferRegistry();
        RoomAudioRingBuffer first = registry.get(1);
        RoomAudioRingBuffer second = registry.get(2);
        first.offer(new byte[] {1, 0, 2, 0});
        second.offer(new byte[] {9, 0});
        AtomicReference<byte[]> consumed = new AtomicReference<>();
        VadSegmenter segmenter =
                (pcm, sampleRate) -> {
                    consumed.set(pcm);
                    return List.of(new SpeechSegment(pcm, 0, 1));
                };
        PerRoomVadPipeline pipeline = new PerRoomVadPipeline(registry, segmenter);

        List<SpeechSegment> result = pipeline.drain(1);

        assertThat(result).hasSize(1);
        assertThat(consumed.get()).containsExactly(1, 0, 2, 0);
        assertThat(first.queuePendingCount()).isZero();
        assertThat(second.queuePendingCount()).isEqualTo(1);
    }
}
