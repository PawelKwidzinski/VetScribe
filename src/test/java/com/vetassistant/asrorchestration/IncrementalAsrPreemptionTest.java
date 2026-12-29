package com.vetassistant.asrorchestration;

import static org.assertj.core.api.Assertions.assertThat;

import com.vetassistant.session.rooms.RoomAudioRingBufferRegistry;
import com.vetassistant.session.rooms.TranscriptRepository;
import java.io.IOException;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class IncrementalAsrPreemptionTest {
    @Test
    void shouldUseBoundedLimiterForIncrementalInference() throws IOException {
        RoomAudioRingBufferRegistry rooms = new RoomAudioRingBufferRegistry();
        rooms.get(1).offer(new byte[] {1, 0});
        PerRoomVadPipeline pipeline =
                new PerRoomVadPipeline(
                        rooms,
                        (pcm, sampleRate) -> List.of(new SpeechSegment(new byte[] {1, 0}, 0, 32)));
        AtomicInteger calls = new AtomicInteger();
        WhisperSidecar sidecar =
                segment -> {
                    calls.incrementAndGet();
                    return new WhisperHypothesis("Puls 14,2", 0.1f, -0.2f, 1.1f);
                };
        IncrementalAsrService service =
                new IncrementalAsrService(
                        pipeline,
                        sidecar,
                        new AsrTranscriptStore(),
                        new TranscriptRepository(),
                        new LexiconRepository(),
                        new AsrConcurrencyLimiter());

        List<TranscriptSegment> result = service.processRoom(UUID.randomUUID(), 1);

        assertThat(result).hasSize(1);
        assertThat(calls).hasValue(1);
    }
}
