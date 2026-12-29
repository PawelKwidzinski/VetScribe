package com.vetassistant.notegeneration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.vetassistant.asrorchestration.AsrTranscriptStore;
import com.vetassistant.dictionary.DiagnosisCodeEntry;
import com.vetassistant.dictionary.DiagnosisCodeRepository;
import com.vetassistant.metrics.ClinicalMetric;
import com.vetassistant.metrics.MetricRepository;
import com.vetassistant.metrics.MetricSource;
import com.vetassistant.metrics.MetricStatus;
import com.vetassistant.privacy.AuditEvent;
import com.vetassistant.privacy.AuditEventType;
import com.vetassistant.privacy.AuditLogWriter;
import com.vetassistant.privacy.RamPurgeHelper;
import com.vetassistant.session.rooms.ConsentState;
import com.vetassistant.session.rooms.RecordingState;
import com.vetassistant.session.rooms.RoomAudioRingBuffer;
import com.vetassistant.session.rooms.Session;
import com.vetassistant.session.rooms.SessionBufferRegistry;
import com.vetassistant.session.rooms.SessionRepository;
import com.vetassistant.session.rooms.Species;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentCaptor;

class SoapApprovalServiceTest {
    private SessionRepository sessions;
    private SoapDraftRepository drafts;
    private MetricRepository metrics;
    private DiagnosisCodeRepository diagnosisCodes;
    private ApprovedExportSnapshotRepository snapshots;
    private SessionBufferRegistry buffers;
    private AsrTranscriptStore transcripts;
    private AuditLogWriter auditLogWriter;
    private SoapApprovalService service;

    @TempDir Path exportDirectory;

    @BeforeEach
    void setUp() {
        sessions = new SessionRepository();
        buffers = new SessionBufferRegistry(new RamPurgeHelper());
        drafts = new SoapDraftRepository(buffers);
        metrics = new MetricRepository(buffers);
        diagnosisCodes = new DiagnosisCodeRepository(buffers);
        snapshots = new ApprovedExportSnapshotRepository();
        transcripts = new AsrTranscriptStore(buffers);
        auditLogWriter = mock(AuditLogWriter.class);
        service =
                new SoapApprovalService(
                        sessions,
                        drafts,
                        metrics,
                        diagnosisCodes,
                        snapshots,
                        buffers,
                        auditLogWriter);
    }

    @Test
    void shouldRequireExplicitApprovalConfirmation() {
        UUID sessionId = UUID.randomUUID();
        sessions.save(session(sessionId, false));
        drafts.save(draft(sessionId, false));

        assertThatThrownBy(() -> service.approve(sessionId, new ApproveRequest(false)))
                .isInstanceOf(ApprovalConfirmationException.class)
                .hasMessage("APPROVAL_CONFIRMATION_REQUIRED");

        assertThat(sessions.findById(sessionId).orElseThrow().isApproved()).isFalse();
        assertThat(drafts.findBySessionId(sessionId)).isPresent();
        assertThat(snapshots.findBySessionId(sessionId)).isEmpty();
        verifyNoInteractions(auditLogWriter);
    }

    @Test
    void shouldPreserveApprovedEditsAndGroundedCodesInVolatileSnapshot() throws Exception {
        UUID sessionId = UUID.randomUUID();
        sessions.save(session(sessionId, false));
        drafts.save(draft(sessionId, false));
        ClinicalMetric metric = metric(sessionId);
        metrics.save(metric);
        DiagnosisCodeEntry diagnosis = diagnosis(sessionId);
        diagnosisCodes.save(diagnosis);
        transcripts.add(sessionId, 1, 0, 100, "transcript");
        RoomAudioRingBuffer audio = new RoomAudioRingBuffer(1, 1024);
        audio.offer(new byte[] {1, 2});
        buffers.register(sessionId, audio);

        ApprovalResult result = service.approve(sessionId, new ApproveRequest(true));

        assertThat(result.approved()).isTrue();
        assertThat(result.approvedTimestamp()).isNotNull();
        assertThat(result.purgeLatencyMs()).isLessThan(1000);
        assertThat(result.purgeStatus()).isEqualTo("RAM_PURGED_SUCCESS");
        assertThat(result.approvedSnapshotReady()).isTrue();
        assertThat(sessions.findById(sessionId).orElseThrow().isApproved()).isTrue();
        assertThat(sessions.findById(sessionId).orElseThrow().recordingState())
                .isEqualTo(RecordingState.APPROVED);

        ApprovedExportSnapshot snapshot = snapshots.findBySessionId(sessionId).orElseThrow();
        assertThat(snapshot.soapDraft().sectionS()).isEqualTo("edited S");
        assertThat(snapshot.soapDraft().sectionO()).isEqualTo("edited O");
        assertThat(snapshot.soapDraft().approved()).isTrue();
        assertThat(snapshot.metrics()).containsExactly(metric);
        assertThat(snapshot.diagnosisCodes()).containsExactly(diagnosis);

        assertThat(drafts.findBySessionId(sessionId)).isEmpty();
        assertThat(metrics.findBySessionId(sessionId)).isEmpty();
        assertThat(diagnosisCodes.findBySessionId(sessionId)).isEmpty();
        assertThat(transcripts.findBySessionId(sessionId)).isEmpty();
        assertThat(audio.sizeBytes()).isZero();
        assertThat(audio.queuePendingCount()).isZero();
        try (Stream<Path> files = Files.list(exportDirectory)) {
            assertThat(files).isEmpty();
        }

        ArgumentCaptor<AuditEvent> events = ArgumentCaptor.forClass(AuditEvent.class);
        verify(auditLogWriter, times(2)).write(events.capture());
        assertThat(events.getAllValues())
                .extracting(AuditEvent::eventType)
                .containsExactly(AuditEventType.NOTE_APPROVED, AuditEventType.RAM_PURGED);
        assertThat(events.getAllValues().get(0).status()).isEqualTo("SUCCESS");
        assertThat(events.getAllValues().get(0).consentClauseVersion()).isEqualTo("v1.3");
        assertThat(events.getAllValues().get(1).status()).isEqualTo("RAM_PURGED_SUCCESS");
        assertThat(events.getAllValues().get(1).purgeLatencyMs())
                .isEqualByComparingTo(BigDecimal.valueOf(result.purgeLatencyMs()));
    }

    @Test
    void shouldLockAlreadyApprovedSession() {
        UUID sessionId = UUID.randomUUID();
        sessions.save(session(sessionId, true));
        drafts.save(draft(sessionId, true));

        assertThatThrownBy(() -> service.approve(sessionId, new ApproveRequest(true)))
                .isInstanceOf(SoapApprovedLockedException.class)
                .hasMessage("SOAP_APPROVED_LOCKED");
    }

    private Session session(UUID sessionId, boolean approved) {
        return new Session(
                sessionId,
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

    private SoapDraft draft(UUID sessionId, boolean approved) {
        return new SoapDraft(
                UUID.randomUUID(),
                sessionId,
                "edited S",
                "edited O",
                "edited A",
                "edited P",
                approved,
                approved ? Instant.now() : null,
                2,
                Instant.now());
    }

    private ClinicalMetric metric(UUID sessionId) {
        return new ClinicalMetric(
                UUID.randomUUID(),
                sessionId,
                "SpO₂",
                null,
                "98%",
                new BigDecimal("98"),
                "%",
                MetricStatus.VALID,
                false,
                true,
                "✎",
                MetricSource.CUSTOM,
                false,
                true,
                "custom parameter");
    }

    private DiagnosisCodeEntry diagnosis(UUID sessionId) {
        return new DiagnosisCodeEntry(
                UUID.randomUUID(),
                sessionId,
                "A01",
                "VN01",
                "Rozpoznanie",
                "Latin name",
                "Dog",
                true);
    }
}
