package com.vetassistant.asrorchestration;

import static org.assertj.core.api.Assertions.assertThat;

import com.vetassistant.session.rooms.RoomAudioRingBufferRegistry;
import com.vetassistant.session.rooms.TranscriptRepository;
import java.io.IOException;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class AsrDiagnosticsMetricsTest {
    @Test
    void shouldIntegrateFinalAndDrainMetricsWithIncrementalAsr() throws IOException {
        AsrConcurrencyLimiter limiter = new AsrConcurrencyLimiter();
        RoomAudioRingBufferRegistry rooms = new RoomAudioRingBufferRegistry();
        rooms.get(1).offer(new byte[] {1, 0});
        PerRoomVadPipeline pipeline =
                new PerRoomVadPipeline(
                        rooms,
                        (pcm, sampleRate) -> List.of(new SpeechSegment(new byte[] {1, 0}, 0, 32)));
        WhisperSidecar sidecar = segment -> new WhisperHypothesis("Puls 14,2", 0.1f, -0.2f, 1.1f);
        IncrementalAsrService service =
                new IncrementalAsrService(
                        pipeline,
                        sidecar,
                        new AsrTranscriptStore(),
                        new TranscriptRepository(),
                        new LexiconRepository(),
                        limiter);

        service.processRoom(UUID.randomUUID(), 1);
        var snapshot = limiter.snapshot();

        assertThat(snapshot.finalizedInferenceCount()).isEqualTo(1);
        assertThat(snapshot.finalizedRTF()).isPositive();
        assertThat(snapshot.drainLatencyMs()).isNotNull();
        assertThat(snapshot.drainLatencyMs()).isGreaterThanOrEqualTo(0);
    }
}
