package com.vetassistant.notegeneration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.vetassistant.privacy.AuditLogWriter;
import com.vetassistant.privacy.RamPurgeHelper;
import com.vetassistant.privacy.RamPurgeResult;
import com.vetassistant.session.rooms.ConsentState;
import com.vetassistant.session.rooms.RecordingLifecycleService;
import com.vetassistant.session.rooms.RecordingState;
import com.vetassistant.session.rooms.RoomAudioRingBufferRegistry;
import com.vetassistant.session.rooms.Session;
import com.vetassistant.session.rooms.SessionBufferRegistry;
import com.vetassistant.session.rooms.SessionRepository;
import com.vetassistant.session.rooms.Species;
import com.vetassistant.session.rooms.WebSocketSessionRegistry;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class SoapDraftServiceTest {
    private SessionRepository sessions;
    private SoapDraftRepository drafts;
    private SoapDraftService service;

    @BeforeEach
    void setUp() {
        sessions = new SessionRepository();
        drafts = new SoapDraftRepository();
        service = new SoapDraftService(sessions, drafts);
    }

    @Test
    void shouldReturnSynthesizedDraftFromVolatileRam() {
        UUID sessionId = UUID.randomUUID();
        sessions.save(session(sessionId, false));
        SoapDraft draft = draft(sessionId, "S", "O", "A", "P", 0);
        drafts.save(draft);

        assertThat(service.getDraft(sessionId)).isEqualTo(draft);
    }

    @Test
    void shouldApplyClinicianEditsAndIncrementRevision() {
        UUID sessionId = UUID.randomUUID();
        sessions.save(session(sessionId, false));
        SoapDraft previous = draft(sessionId, "S", "O", "A", "P", 2);
        drafts.save(previous);

        SoapDraft result =
                service.editDraft(
                        sessionId, new SoapEditRequest("edited S", null, "edited A", null));

        assertThat(result.draftId()).isEqualTo(previous.draftId());
        assertThat(result.sectionS()).isEqualTo("edited S");
        assertThat(result.sectionO()).isEqualTo("O");
        assertThat(result.sectionA()).isEqualTo("edited A");
        assertThat(result.sectionP()).isEqualTo("P");
        assertThat(result.revisionCount()).isEqualTo(3);
        assertThat(result.lastModifiedAt()).isAfter(previous.lastModifiedAt());
        assertThat(drafts.findBySessionId(sessionId)).contains(result);
    }

    @Test
    void shouldRejectEmptyEdit() {
        UUID sessionId = UUID.randomUUID();
        sessions.save(session(sessionId, false));
        drafts.save(draft(sessionId, "S", "O", "A", "P", 0));

        assertThatThrownBy(() ->
                        service.editDraft(sessionId, new SoapEditRequest(null, null, null, null)))
                .isInstanceOf(SoapEditInvalidException.class);
    }

    @Test
    void shouldLockApprovedSession() {
        UUID sessionId = UUID.randomUUID();
        sessions.save(session(sessionId, true));
        drafts.save(draft(sessionId, "S", "O", "A", "P", 0));

        assertThatThrownBy(() ->
                        service.editDraft(sessionId, new SoapEditRequest("edit", null, null, null)))
                .isInstanceOf(SoapApprovedLockedException.class)
                .hasMessage("SOAP_APPROVED_LOCKED");
    }

    @Test
    void shouldReturnNotFoundForMissingDraft() {
        UUID sessionId = UUID.randomUUID();
        sessions.save(session(sessionId, false));

        assertThatThrownBy(() -> service.getDraft(sessionId))
                .isInstanceOf(SoapDraftNotFoundException.class);
    }

    @Test
    void shouldPurgeEditedDraftWithSessionBuffers() {
        SessionBufferRegistry buffers = new SessionBufferRegistry(new RamPurgeHelper());
        SoapDraftRepository repository = new SoapDraftRepository(buffers);
        UUID sessionId = UUID.randomUUID();
        sessions.save(session(sessionId, false));
        repository.save(draft(sessionId, "S", "O", "A", "P", 0));

        RamPurgeResult result = buffers.purge(sessionId);

        assertThat(repository.findBySessionId(sessionId)).isEmpty();
        assertThat(result.purgeLatencyMs()).isLessThan(1000);
    }

    @Test
    void shouldPurgeOnRecordingCancellation() {
        SessionBufferRegistry buffers = new SessionBufferRegistry(new RamPurgeHelper());
        SoapDraftRepository repository = new SoapDraftRepository(buffers);
        UUID sessionId = UUID.randomUUID();
        sessions.save(session(sessionId, false).withRecordingStarted(Instant.now()));
        repository.save(draft(sessionId, "S", "O", "A", "P", 0));
        RecordingLifecycleService lifecycleService =
                new RecordingLifecycleService(
                        sessions,
                        new RoomAudioRingBufferRegistry(),
                        buffers,
                        new WebSocketSessionRegistry(),
                        Mockito.mock(AuditLogWriter.class));

        lifecycleService.cancelRecording(sessionId);

        assertThat(repository.findBySessionId(sessionId)).isEmpty();
    }

    private Session session(UUID id, boolean approved) {
        return new Session(
                id,
                1,
                Species.Dog,
                ConsentState.CONSENT_GRANTED,
                "v1.3",
                Instant.now(),
                false,
                true,
                approved ? RecordingState.APPROVED : RecordingState.ENDED,
                null,
                Instant.now(),
                null,
                approved);
    }

    private SoapDraft draft(UUID sessionId, String s, String o, String a, String p, int revision) {
        return new SoapDraft(
                UUID.randomUUID(), sessionId, s, o, a, p, false, null, revision, Instant.now());
    }
}
