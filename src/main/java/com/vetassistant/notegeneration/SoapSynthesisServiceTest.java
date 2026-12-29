package com.vetassistant.notegeneration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.vetassistant.asrorchestration.AsrTranscriptStore;
import com.vetassistant.session.rooms.ConsentState;
import com.vetassistant.session.rooms.RecordingState;
import com.vetassistant.session.rooms.Session;
import com.vetassistant.session.rooms.SessionRepository;
import com.vetassistant.session.rooms.Species;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class SoapSynthesisServiceTest {
    @Test
    void shouldSynthesizeVolatileSoapOnlyAfterRecordingEnds() {
        SessionRepository sessions = new SessionRepository();
        AsrTranscriptStore transcripts = new AsrTranscriptStore();
        SoapDraftRepository drafts = new SoapDraftRepository();
        UUID sessionId = UUID.randomUUID();
        sessions.save(session(sessionId, RecordingState.ENDED));
        transcripts.add(sessionId, 1, 0, 100, "Właściciel zgłasza kaszel");
        SoapSynthesisService service =
                new SoapSynthesisService(
                        sessions,
                        transcripts,
                        drafts,
                        prompt ->
                                "{\"S\":\"Kaszel\",\"O\":\"BAR\",\"A\":\"Badanie\",\"P\":\"Plan\"}");

        SoapDraft draft = service.synthesize(sessionId);

        assertThat(draft.sectionS()).isEqualTo("Kaszel");
        assertThat(draft.sectionO()).isEqualTo("BAR");
        assertThat(draft.sectionA()).isEqualTo("Badanie");
        assertThat(draft.sectionP()).isEqualTo("Plan");
        assertThat(draft.approved()).isFalse();
        assertThat(drafts.findBySessionId(sessionId)).contains(draft);
    }

    @Test
    void shouldRejectSynthesisWhileRecording() {
        SessionRepository sessions = new SessionRepository();
        UUID sessionId = UUID.randomUUID();
        sessions.save(session(sessionId, RecordingState.RECORDING));
        SoapSynthesisService service =
                new SoapSynthesisService(
                        sessions,
                        new AsrTranscriptStore(),
                        new SoapDraftRepository(),
                        prompt -> "{}");

        assertThatThrownBy(() -> service.synthesize(sessionId))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("RECORDING_END");
    }

    private Session session(UUID sessionId, RecordingState state) {
        return new Session(
                sessionId,
                1,
                Species.Dog,
                ConsentState.CONSENT_GRANTED,
                "v1.3",
                Instant.now(),
                false,
                true,
                state,
                null,
                Instant.now(),
                null,
                false);
    }
}
