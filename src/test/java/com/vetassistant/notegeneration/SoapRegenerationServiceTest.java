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

class SoapRegenerationServiceTest {
    @Test
    void shouldRunSynthesisAndIncrementRevisionInsteadOfCopyingDraft() {
        UUID sessionId = UUID.randomUUID();
        SessionRepository sessions = new SessionRepository();
        sessions.save(session(sessionId, false, false, RecordingState.ENDED));
        AsrTranscriptStore transcripts = new AsrTranscriptStore();
        transcripts.add(sessionId, 1, 0, 100, "Puls 14,2");
        SoapDraftRepository drafts = new SoapDraftRepository();
        drafts.save(
                new SoapDraft(
                        UUID.randomUUID(),
                        sessionId,
                        "old",
                        "old",
                        "old",
                        "old",
                        false,
                        null,
                        1,
                        Instant.now()));
        SoapSynthesisService synthesis =
                new SoapSynthesisService(
                        sessions,
                        transcripts,
                        drafts,
                        prompt ->
                                "{\"S\":\"new\",\"O\":\"Puls 14,2\",\"A\":\"new\",\"P\":\"new\"}");
        SoapRegenerationService service =
                new SoapRegenerationService(sessions, transcripts, drafts, synthesis);

        SoapDraft result = service.regenerate(sessionId);

        assertThat(result.sectionS()).isEqualTo("new");
        assertThat(result.sectionO()).isEqualTo("Puls 14,2");
        assertThat(result.revisionCount()).isEqualTo(2);
    }

    @Test
    void shouldRejectClinicianOnlySessionWithoutTranscript() {
        UUID sessionId = UUID.randomUUID();
        SessionRepository sessions = new SessionRepository();
        sessions.save(session(sessionId, true, false, RecordingState.AWAITING_APPROVAL));
        SoapRegenerationService service =
                new SoapRegenerationService(
                        sessions,
                        new AsrTranscriptStore(),
                        new SoapDraftRepository(),
                        new SoapSynthesisService(
                                sessions,
                                new AsrTranscriptStore(),
                                new SoapDraftRepository(),
                                prompt -> "{}"));

        assertThatThrownBy(() -> service.regenerate(sessionId))
                .isInstanceOf(ClinicianNoteNoTranscriptException.class)
                .hasMessage("CLINICIAN_NOTE_NO_TRANSCRIPT");
    }

    @Test
    void shouldLockApprovedSessionBeforeCallingSynthesis() {
        UUID sessionId = UUID.randomUUID();
        SessionRepository sessions = new SessionRepository();
        sessions.save(session(sessionId, false, true, RecordingState.APPROVED));
        SoapRegenerationService service =
                new SoapRegenerationService(
                        sessions,
                        new AsrTranscriptStore(),
                        new SoapDraftRepository(),
                        new SoapSynthesisService(
                                sessions,
                                new AsrTranscriptStore(),
                                new SoapDraftRepository(),
                                prompt -> {
                                    throw new AssertionError("must not call sidecar");
                                }));

        assertThatThrownBy(() -> service.regenerate(sessionId))
                .isInstanceOf(SoapApprovedLockedException.class)
                .hasMessage("SOAP_APPROVED_LOCKED");
    }

    private Session session(
            UUID id, boolean clinicianOnly, boolean approved, RecordingState state) {
        return new Session(
                id,
                1,
                Species.Dog,
                ConsentState.CONSENT_GRANTED,
                "v1.3",
                Instant.now(),
                clinicianOnly,
                !clinicianOnly,
                state,
                null,
                Instant.now(),
                null,
                approved);
    }
}
