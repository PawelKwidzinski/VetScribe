package com.vetassistant.asrorchestration;

import static org.assertj.core.api.Assertions.assertThat;

import com.vetassistant.session.rooms.SpeakerRole;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class AsrTranscriptStoreTest {
    @Test
    void shouldStoreOrderedVolatileSegmentsAndPreserveDecimals() {
        AsrTranscriptStore store = new AsrTranscriptStore();
        UUID sessionId = UUID.randomUUID();

        TranscriptSegment first = store.add(sessionId, 1, 0, 100, "Temperatura 38,6");
        TranscriptSegment second = store.add(sessionId, 1, 100, 200, "Puls 14,2");

        List<TranscriptSegment> segments = store.findBySessionId(sessionId);
        assertThat(segments).containsExactly(first, second);
        assertThat(segments).extracting(TranscriptSegment::sequenceOrder).containsExactly(0, 1);
        assertThat(segments)
                .extracting(TranscriptSegment::speakerRole)
                .containsOnly(SpeakerRole.UNKNOWN);
        assertThat(store.findBySessionId(sessionId)).hasSize(2);
        store.clearSession(sessionId);
        assertThat(store.findBySessionId(sessionId)).isEmpty();
    }
}
