package com.vetassistant.asrorchestration;

import static org.assertj.core.api.Assertions.assertThat;

import com.vetassistant.session.rooms.RoomAudioRingBufferRegistry;
import com.vetassistant.session.rooms.TranscriptRepository;
import java.io.IOException;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class IncrementalAsrConfidenceTest {
    @Test
    void shouldDiscardRejectedHypothesisWithoutTranscriptSideEffects() throws IOException {
        RoomAudioRingBufferRegistry rooms = new RoomAudioRingBufferRegistry();
        rooms.get(1).offer(new byte[] {1, 0});
        PerRoomVadPipeline pipeline =
                new PerRoomVadPipeline(
                        rooms,
                        (pcm, sampleRate) -> List.of(new SpeechSegment(new byte[] {1, 0}, 0, 32)));
        AsrTranscriptStore store = new AsrTranscriptStore();
        TranscriptRepository compatibility = new TranscriptRepository();
        IncrementalAsrService service =
                new IncrementalAsrService(
                        pipeline,
                        segment -> new WhisperHypothesis("bark", 0.9f, -0.1f, 1.0f),
                        store,
                        compatibility,
                        new LexiconRepository());
        UUID sessionId = UUID.randomUUID();

        List<TranscriptSegment> result = service.processRoom(sessionId, 1);

        assertThat(result).isEmpty();
        assertThat(store.hasTranscript(sessionId)).isFalse();
        assertThat(compatibility.hasTranscript(sessionId)).isFalse();
    }
}
