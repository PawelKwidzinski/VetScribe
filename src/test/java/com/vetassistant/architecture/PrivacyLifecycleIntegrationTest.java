package com.vetassistant.architecture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.vetassistant.asrorchestration.AsrTranscriptStore;
import com.vetassistant.asrorchestration.PerRoomVadPipeline;
import com.vetassistant.dictionary.DiagnosisCodeRepository;
import com.vetassistant.metrics.ClinicalMetric;
import com.vetassistant.metrics.MetricRepository;
import com.vetassistant.metrics.MetricSource;
import com.vetassistant.metrics.MetricStatus;
import com.vetassistant.notegeneration.ApproveRequest;
import com.vetassistant.notegeneration.ApprovedExportSnapshotRepository;
import com.vetassistant.notegeneration.SoapApprovalService;
import com.vetassistant.notegeneration.SoapDraft;
import com.vetassistant.notegeneration.SoapDraftRepository;
import com.vetassistant.notegeneration.SoloVulkanSwapGate;
import com.vetassistant.privacy.AuditEvent;
import com.vetassistant.privacy.AuditEventType;
import com.vetassistant.privacy.AuditLogWriter;
import com.vetassistant.privacy.RamPurgeHelper;
import com.vetassistant.privacy.RamPurgeResult;
import com.vetassistant.session.rooms.ConsentState;
import com.vetassistant.session.rooms.RecordingLifecycleService;
import com.vetassistant.session.rooms.RecordingState;
import com.vetassistant.session.rooms.RoomAudioRingBuffer;
import com.vetassistant.session.rooms.RoomAudioRingBufferRegistry;
import com.vetassistant.session.rooms.Session;
import com.vetassistant.session.rooms.SessionBufferRegistry;
import com.vetassistant.session.rooms.SessionRepository;
import com.vetassistant.session.rooms.Species;
import com.vetassistant.session.rooms.TranscriptRepository;
import com.vetassistant.session.rooms.WebSocketSessionRegistry;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CancellationException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class PrivacyLifecycleIntegrationTest {
    @Test
    void shouldPurgeCompatibilityTranscriptAndLastDrainedPcm() {
        UUID sessionId = UUID.randomUUID();
        SessionBufferRegistry buffers = new SessionBufferRegistry(new RamPurgeHelper());
        TranscriptRepository transcripts = new TranscriptRepository();
        transcripts.addSegment(sessionId, "sensitive transcript payload");
        buffers.register(sessionId, () -> transcripts.clearSession(sessionId));

        RoomAudioRingBufferRegistry rooms = new RoomAudioRingBufferRegistry();
        rooms.get(1).offer(new byte[] {1, 0, 2, 0});
        PerRoomVadPipeline pipeline = new PerRoomVadPipeline(rooms, (pcm, sampleRate) -> List.of());
        pipeline.drain(1);
        buffers.register(sessionId, () -> pipeline.clear(1));

        RamPurgeResult result = buffers.purge(sessionId);
        pipeline.requeue(1);

        assertThat(transcripts.getSegments(sessionId)).isEmpty();
        assertThat(rooms.get(1).queuePendingCount()).isZero();
        assertThat(result.purgeLatencyMs()).isLessThan(1000);
        AuditEvent evidence = AuditEvent.ramPurgedSuccess(sessionId, result);
        assertThat(evidence.status()).isEqualTo("RAM_PURGED_SUCCESS");
        assertThat(evidence.purgeLatencyMs().longValue()).isLessThan(1000);
    }

    @Test
    void shouldPurgeVolatileClinicalStateWithoutWritingAudioOrTranscriptFiles(@TempDir Path tempDir)
            throws Exception {
        UUID sessionId = UUID.randomUUID();
        SessionBufferRegistry buffers = new SessionBufferRegistry(new RamPurgeHelper());
        RoomAudioRingBuffer audio = new RoomAudioRingBuffer(1, 128);
        audio.offer(new byte[] {1, 0, 2, 0});
        buffers.register(sessionId, audio);
        AsrTranscriptStore transcripts = new AsrTranscriptStore(buffers);
        transcripts.add(sessionId, 1, 0, 100, "owner Alice pet Rex microchip 12345678901234567");
        MetricRepository metrics = new MetricRepository(buffers);
        metrics.save(metric(sessionId));
        SoapDraftRepository drafts = new SoapDraftRepository(buffers);
        drafts.save(draft(sessionId));

        assertThat(audio.sizeBytes()).isPositive();
        assertThat(transcripts.hasTranscript(sessionId)).isTrue();
        assertThat(metrics.findBySessionId(sessionId)).hasSize(1);
        assertThat(drafts.findBySessionId(sessionId)).isPresent();

        RamPurgeResult result = buffers.purge(sessionId);

        assertThat(audio.sizeBytes()).isZero();
        assertThat(audio.queuePendingCount()).isZero();
        assertThat(transcripts.hasTranscript(sessionId)).isFalse();
        assertThat(metrics.findBySessionId(sessionId)).isEmpty();
        assertThat(drafts.findBySessionId(sessionId)).isEmpty();
        assertThat(result.purgeLatencyMs()).isLessThan(1000);
        try (Stream<Path> files = Files.list(tempDir)) {
            assertThat(files.toList()).isEmpty();
        }
    }

    @Test
    void shouldPurgeOnApprovalAndCancellationAndRecordEvidence() {
        assertApprovalPurgeEvidence();
        assertCancellationPurgeEvidence();
    }

    @Test
    void shouldReleaseSoloVulkanSwapGateOnEveryTerminationTrigger() {
        for (String trigger : List.of("completion", "failure", "cancellation", "revocation")) {
            SoloVulkanSwapGate gate = new SoloVulkanSwapGate();
            SoloVulkanSwapGate.EngineLease lease = gate.acquire();
            try {
                assertThat(gate.isHeavyEngineResident()).as(trigger).isTrue();
                if (trigger.equals("failure")) {
                    throw new IllegalStateException("simulated failure");
                }
                if (trigger.equals("cancellation") || trigger.equals("revocation")) {
                    throw new CancellationException("simulated " + trigger);
                }
            } catch (RuntimeException exception) {
                assertThat(trigger).isIn("failure", "cancellation", "revocation");
            } finally {
                lease.close();
            }
            assertThat(gate.isHeavyEngineResident()).as(trigger).isFalse();
            assertThat(lease.isClosed()).as(trigger).isTrue();
        }
    }

    @Test
    void shouldRestoreBuffersWhenPurgeFailsSoRetryCannotReportFalseSuccess() {
        UUID sessionId = UUID.randomUUID();
        AtomicBoolean fail = new AtomicBoolean(true);
        AtomicBoolean cleared = new AtomicBoolean();
        SessionBufferRegistry buffers = new SessionBufferRegistry(new RamPurgeHelper());
        buffers.register(
                sessionId,
                () -> {
                    if (fail.get()) {
                        throw new IllegalStateException("purge failed");
                    }
                    cleared.set(true);
                });

        assertThatThrownBy(() -> buffers.purge(sessionId))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("purge failed");
        fail.set(false);
        RamPurgeResult retry = buffers.purge(sessionId);

        assertThat(cleared).isTrue();
        assertThat(retry.purgeLatencyMs()).isLessThan(1000);
    }

    @Test
    void shouldNotAllowFailedPurgeToBeReportedAsSuccess() {
        SessionBufferRegistry buffers = new SessionBufferRegistry(new RamPurgeHelper());
        UUID sessionId = UUID.randomUUID();
        buffers.register(
                sessionId,
                () -> {
                    throw new IllegalStateException("purge failed");
                });

        assertThatThrownBy(() -> buffers.purge(sessionId))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("purge failed");
    }

    private void assertApprovalPurgeEvidence() {
        UUID sessionId = UUID.randomUUID();
        SessionRepository sessions = new SessionRepository();
        sessions.save(session(sessionId, RecordingState.ENDED));
        SessionBufferRegistry buffers = new SessionBufferRegistry(new RamPurgeHelper());
        AuditLogWriter writer =
                new AuditLogWriter(org.mockito.Mockito.mock(org.slf4j.Logger.class));
        SoapDraftRepository drafts = new SoapDraftRepository(buffers);
        MetricRepository metrics = new MetricRepository(buffers);
        RoomAudioRingBuffer audio = new RoomAudioRingBuffer(1, 128);
        audio.offer(new byte[] {1, 0});
        buffers.register(sessionId, audio);
        drafts.save(draft(sessionId));
        metrics.save(metric(sessionId));
        SoapApprovalService service =
                new SoapApprovalService(
                        sessions,
                        drafts,
                        metrics,
                        new DiagnosisCodeRepository(buffers),
                        new ApprovedExportSnapshotRepository(),
                        buffers,
                        writer);

        service.approve(sessionId, new ApproveRequest(true));

        assertThat(drafts.findBySessionId(sessionId)).isEmpty();
        assertThat(metrics.findBySessionId(sessionId)).isEmpty();
        assertThat(audio.sizeBytes()).isZero();
        assertPurgeEvidence(writer, sessionId);
    }

    private void assertCancellationPurgeEvidence() {
        UUID sessionId = UUID.randomUUID();
        SessionRepository sessions = new SessionRepository();
        sessions.save(session(sessionId, RecordingState.RECORDING));
        SessionBufferRegistry buffers = new SessionBufferRegistry(new RamPurgeHelper());
        AuditLogWriter writer =
                new AuditLogWriter(org.mockito.Mockito.mock(org.slf4j.Logger.class));
        RoomAudioRingBufferRegistry rooms = new RoomAudioRingBufferRegistry();
        RoomAudioRingBuffer audio = rooms.get(1);
        audio.offer(new byte[] {1, 0});
        buffers.register(sessionId, audio);
        RecordingLifecycleService service =
                new RecordingLifecycleService(
                        sessions, rooms, buffers, new WebSocketSessionRegistry(), writer);

        service.cancelRecording(sessionId);

        assertThat(audio.sizeBytes()).isZero();
        assertPurgeEvidence(writer, sessionId);
    }

    private static void assertPurgeEvidence(AuditLogWriter writer, UUID sessionId) {
        AuditEvent purge =
                writer.findBySessionId(sessionId).stream()
                        .filter(event -> "RAM_PURGED_SUCCESS".equals(event.status()))
                        .findFirst()
                        .orElseThrow();
        assertThat(purge.eventType()).isEqualTo(AuditEventType.RAM_PURGED);
        assertThat(purge.purgeLatencyMs().longValue()).isLessThan(1000);
    }

    private static Session session(UUID sessionId, RecordingState recordingState) {
        return new Session(
                sessionId,
                1,
                Species.Dog,
                ConsentState.CONSENT_GRANTED,
                "v1.3",
                Instant.now(),
                false,
                true,
                recordingState,
                null,
                Instant.now(),
                null,
                false);
    }

    private static ClinicalMetric metric(UUID sessionId) {
        return new ClinicalMetric(
                UUID.randomUUID(),
                sessionId,
                "rectalTemp",
                1,
                "38,6",
                new BigDecimal("38.6"),
                "°C",
                MetricStatus.VALID,
                false,
                false,
                null,
                MetricSource.SPOKEN,
                true,
                false,
                "37,5–39,5 °C");
    }

    private static SoapDraft draft(UUID sessionId) {
        return new SoapDraft(
                UUID.randomUUID(),
                sessionId,
                "subjective",
                "objective",
                "assessment",
                "plan",
                false,
                null,
                0,
                Instant.now());
    }
}
