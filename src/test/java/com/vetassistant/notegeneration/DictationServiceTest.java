package com.vetassistant.notegeneration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;

import com.vetassistant.asrorchestration.AsrSidecarException;
import com.vetassistant.asrorchestration.AsrTranscriptStore;
import com.vetassistant.asrorchestration.DictationSection;
import com.vetassistant.asrorchestration.LexiconRepository;
import com.vetassistant.asrorchestration.TranscriptSegment;
import com.vetassistant.asrorchestration.WhisperHypothesis;
import com.vetassistant.asrorchestration.WhisperSidecar;
import com.vetassistant.privacy.RamPurgeHelper;
import com.vetassistant.privacy.RamPurgeResult;
import com.vetassistant.session.rooms.ConsentState;
import com.vetassistant.session.rooms.RecordingState;
import com.vetassistant.session.rooms.Session;
import com.vetassistant.session.rooms.SessionBufferRegistry;
import com.vetassistant.session.rooms.SessionRepository;
import com.vetassistant.session.rooms.SpeakerRole;
import com.vetassistant.session.rooms.Species;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class DictationServiceTest {
    private SessionRepository sessions;
    private AsrTranscriptStore transcripts;
    private SoapDraftRepository drafts;
    private WhisperSidecar whisper;
    private DictationService service;

    @BeforeEach
    void setUp() throws Exception {
        sessions = new SessionRepository();
        transcripts = new AsrTranscriptStore();
        drafts = new SoapDraftRepository();
        whisper = segment -> new WhisperHypothesis("dictated text", 0.1f, -0.2f, 1.1f);
        service =
                new DictationService(
                        sessions, transcripts, drafts, whisper, new LexiconRepository());
    }

    @Test
    void shouldTranscribeClinicianOnlyDictationIntoTargetSection() throws Exception {
        UUID sessionId = UUID.randomUUID();
        sessions.save(session(sessionId, false, true));

        TranscriptSegment result = service.transcribe(sessionId, DictationSection.A, payload());

        assertThat(result.text()).isEqualTo("dictated text");
        assertThat(result.speakerRole()).isEqualTo(SpeakerRole.CLINICIAN);
        assertThat(transcripts.findBySessionId(sessionId)).containsExactly(result);
        assertThat(drafts.findBySessionId(sessionId).orElseThrow().sectionA())
                .contains("dictated text");
    }

    @Test
    void shouldRejectApprovedDictationBeforeSidecar() throws Exception {
        UUID sessionId = UUID.randomUUID();
        sessions.save(session(sessionId, true, false));
        WhisperSidecar sidecar = Mockito.mock(WhisperSidecar.class);
        DictationService approvedService =
                new DictationService(
                        sessions, transcripts, drafts, sidecar, new LexiconRepository());

        assertThatThrownBy(
                        () -> approvedService.transcribe(sessionId, DictationSection.S, payload()))
                .isInstanceOf(SoapApprovedLockedException.class)
                .hasMessage("SOAP_APPROVED_LOCKED");
        verifyNoInteractions(sidecar);
    }

    @Test
    void shouldPreserveDraftAndTranscriptOnSidecarError() throws Exception {
        UUID sessionId = UUID.randomUUID();
        sessions.save(session(sessionId, false, false));
        SoapDraft original = draft(sessionId);
        drafts.save(original);
        WhisperSidecar failing =
                segment -> {
                    throw new AsrSidecarException("timeout", true, null);
                };
        DictationService failingService =
                new DictationService(
                        sessions, transcripts, drafts, failing, new LexiconRepository());

        assertThatThrownBy(
                        () -> failingService.transcribe(sessionId, DictationSection.O, payload()))
                .isInstanceOf(AsrSidecarException.class);
        assertThat(drafts.findBySessionId(sessionId)).contains(original);
        assertThat(transcripts.findBySessionId(sessionId)).isEmpty();
    }

    @Test
    void shouldRejectInvalidPayloadBeforeSidecar() throws Exception {
        UUID sessionId = UUID.randomUUID();
        sessions.save(session(sessionId, false, false));
        WhisperSidecar sidecar = Mockito.mock(WhisperSidecar.class);
        DictationService invalidService =
                new DictationService(
                        sessions, transcripts, drafts, sidecar, new LexiconRepository());

        assertThatThrownBy(() ->
                        invalidService.transcribe(
                                sessionId, DictationSection.S, ByteBuffer.wrap(new byte[1])))
                .isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(sidecar);
    }

    @Test
    void shouldPurgeDictationBuffers() throws Exception {
        SessionBufferRegistry buffers = new SessionBufferRegistry(new RamPurgeHelper());
        AsrTranscriptStore transcriptStore = new AsrTranscriptStore(buffers);
        SoapDraftRepository draftRepository = new SoapDraftRepository(buffers);
        DictationService purgingService =
                new DictationService(
                        sessions,
                        transcriptStore,
                        draftRepository,
                        whisper,
                        new LexiconRepository());
        UUID sessionId = UUID.randomUUID();
        sessions.save(session(sessionId, false, false));
        purgingService.transcribe(sessionId, DictationSection.P, payload());

        RamPurgeResult result = buffers.purge(sessionId);

        assertThat(transcriptStore.findBySessionId(sessionId)).isEmpty();
        assertThat(draftRepository.findBySessionId(sessionId)).isEmpty();
        assertThat(result.purgeLatencyMs()).isLessThan(1000);
    }

    private Session session(UUID id, boolean approved, boolean clinicianOnly) {
        return new Session(
                id,
                1,
                Species.Dog,
                clinicianOnly ? ConsentState.CONSENT_REVOKED : ConsentState.CONSENT_GRANTED,
                clinicianOnly ? null : "v1.3",
                Instant.now(),
                clinicianOnly,
                clinicianOnly ? null : true,
                approved ? RecordingState.APPROVED : RecordingState.AWAITING_APPROVAL,
                null,
                Instant.now(),
                null,
                approved);
    }

    private SoapDraft draft(UUID sessionId) {
        return new SoapDraft(
                UUID.randomUUID(), sessionId, "S", "O", "A", "P", false, null, 0, Instant.now());
    }

    private ByteBuffer payload() {
        ByteBuffer buffer = ByteBuffer.allocate(3_000 * Float.BYTES).order(ByteOrder.LITTLE_ENDIAN);
        for (int i = 0; i < 3_000; i++) {
            buffer.putFloat(0.1f);
        }
        buffer.flip();
        return buffer;
    }
}
