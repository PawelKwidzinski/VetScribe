package com.vetassistant.asrorchestration;

import static org.assertj.core.api.Assertions.assertThat;

import com.vetassistant.session.rooms.RoomAudioRingBufferRegistry;
import com.vetassistant.session.rooms.TranscriptRepository;
import java.io.IOException;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class IncrementalAsrServiceTest {
    @Test
    void shouldTranscribeCorrectAndStoreOrderedVolatileSegments() throws IOException {
        RoomAudioRingBufferRegistry rooms = new RoomAudioRingBufferRegistry();
        rooms.get(1).offer(new byte[] {1, 0});
        PerRoomVadPipeline pipeline =
                new PerRoomVadPipeline(
                        rooms,
                        (pcm, sampleRate) -> List.of(new SpeechSegment(new byte[] {1, 0}, 0, 32)));
        WhisperSidecar sidecar =
                segment -> new WhisperHypothesis("serenia 38,6", 0.1f, -0.2f, 1.1f);
        AsrTranscriptStore store = new AsrTranscriptStore();
        TranscriptRepository compatibility = new TranscriptRepository();
        IncrementalAsrService service =
                new IncrementalAsrService(
                        pipeline, sidecar, store, compatibility, new LexiconRepository());
        UUID sessionId = UUID.randomUUID();

        List<TranscriptSegment> result = service.processRoom(sessionId, 1);

        assertThat(result).hasSize(1);
        assertThat(result.getFirst().text()).contains("maropitant", "38,6");
        assertThat(result.getFirst().confidenceAccepted()).isTrue();
        assertThat(compatibility.hasTranscript(sessionId)).isTrue();
        assertThat(rooms.get(1).queuePendingCount()).isZero();
    }
}
