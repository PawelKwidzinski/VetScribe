package com.vetassistant.notegeneration;

import static org.assertj.core.api.Assertions.assertThat;

import com.vetassistant.asrorchestration.AsrTranscriptStore;
import com.vetassistant.session.rooms.ConsentState;
import com.vetassistant.session.rooms.RecordingState;
import com.vetassistant.session.rooms.Session;
import com.vetassistant.session.rooms.SessionRepository;
import com.vetassistant.session.rooms.Species;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class SoapSynthesisGroundingTest {
    @Test
    void shouldFallBackToGroundedDraftWhenModelInventsNumbers() {
        SessionRepository sessions = new SessionRepository();
        AsrTranscriptStore transcripts = new AsrTranscriptStore();
        SoapDraftRepository drafts = new SoapDraftRepository();
        UUID sessionId = UUID.randomUUID();
        sessions.save(
                new Session(
                        sessionId,
                        1,
                        Species.Dog,
                        ConsentState.CONSENT_GRANTED,
                        "v1.3",
                        Instant.now(),
                        false,
                        true,
                        RecordingState.ENDED,
                        null,
                        Instant.now(),
                        null,
                        false));
        transcripts.add(
                sessionId,
                1,
                0,
                100,
                "Temperatura 38,6",
                com.vetassistant.session.rooms.SpeakerRole.TECHNICIAN,
                true);
        SoapSynthesisService service =
                new SoapSynthesisService(
                        sessions,
                        transcripts,
                        drafts,
                        prompt -> "{\"S\":\"\",\"O\":\"Temperatura 99,9\",\"A\":\"\",\"P\":\"\"}");

        SoapDraft draft = service.synthesize(sessionId);

        assertThat(draft.sectionO()).contains("38,6");
        assertThat(draft.sectionO()).doesNotContain("99,9");
    }
}
