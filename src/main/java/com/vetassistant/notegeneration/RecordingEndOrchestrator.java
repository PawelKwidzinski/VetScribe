package com.vetassistant.notegeneration;

import com.vetassistant.asrorchestration.AsrRecordingConsumer;
import com.vetassistant.asrorchestration.AsrTranscriptStore;
import com.vetassistant.asrorchestration.IncrementalAsrService;
import com.vetassistant.metrics.ClinicalMetric;
import com.vetassistant.metrics.FailSafeMetricService;
import com.vetassistant.privacy.AuditEvent;
import com.vetassistant.privacy.AuditEventType;
import com.vetassistant.privacy.AuditLogWriter;
import com.vetassistant.session.rooms.ConsentState;
import com.vetassistant.session.rooms.RecordingState;
import com.vetassistant.session.rooms.Session;
import com.vetassistant.session.rooms.SessionNotFoundException;
import com.vetassistant.session.rooms.SessionRepository;
import com.vetassistant.session.rooms.WebSocketSessionRegistry;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/** Coordinates race-free drain, finalized ASR and post-recording SOAP synthesis. */
public final class RecordingEndOrchestrator {
    private final SessionRepository sessionRepository;
    private final IncrementalAsrService asrService;
    private final SoapSynthesisService synthesisService;
    private final AsrTranscriptStore transcriptStore;
    private final SoapDraftRepository draftRepository;
    private final WebSocketSessionRegistry webSocketRegistry;
    private final AuditLogWriter auditLogWriter;
    private final FailSafeMetricService metricService;
    private final AsrRecordingConsumer recordingConsumer;

    public RecordingEndOrchestrator(
            SessionRepository sessionRepository,
            IncrementalAsrService asrService,
            SoapSynthesisService synthesisService,
            AsrTranscriptStore transcriptStore,
            SoapDraftRepository draftRepository,
            WebSocketSessionRegistry webSocketRegistry,
            AuditLogWriter auditLogWriter) {
        this(
                sessionRepository,
                asrService,
                synthesisService,
                transcriptStore,
                draftRepository,
                webSocketRegistry,
                auditLogWriter,
                null);
    }

    public RecordingEndOrchestrator(
            SessionRepository sessionRepository,
            IncrementalAsrService asrService,
            SoapSynthesisService synthesisService,
            AsrTranscriptStore transcriptStore,
            SoapDraftRepository draftRepository,
            WebSocketSessionRegistry webSocketRegistry,
            AuditLogWriter auditLogWriter,
            FailSafeMetricService metricService) {
        this(
                sessionRepository,
                asrService,
                synthesisService,
                transcriptStore,
                draftRepository,
                webSocketRegistry,
                auditLogWriter,
                metricService,
                null);
    }

    public RecordingEndOrchestrator(
            SessionRepository sessionRepository,
            IncrementalAsrService asrService,
            SoapSynthesisService synthesisService,
            AsrTranscriptStore transcriptStore,
            SoapDraftRepository draftRepository,
            WebSocketSessionRegistry webSocketRegistry,
            AuditLogWriter auditLogWriter,
            FailSafeMetricService metricService,
            AsrRecordingConsumer recordingConsumer) {
        this.sessionRepository = Objects.requireNonNull(sessionRepository, "sessionRepository");
        this.asrService = Objects.requireNonNull(asrService, "asrService");
        this.synthesisService = Objects.requireNonNull(synthesisService, "synthesisService");
        this.transcriptStore = Objects.requireNonNull(transcriptStore, "transcriptStore");
        this.draftRepository = Objects.requireNonNull(draftRepository, "draftRepository");
        this.webSocketRegistry = Objects.requireNonNull(webSocketRegistry, "webSocketRegistry");
        this.auditLogWriter = Objects.requireNonNull(auditLogWriter, "auditLogWriter");
        this.metricService = metricService;
        this.recordingConsumer = recordingConsumer;
    }

    public RecordingEndResult endRecording(UUID sessionId) {
        Session session = getSession(sessionId);
        if (session.consentState() != ConsentState.CONSENT_GRANTED
                || session.recordingState() != RecordingState.RECORDING) {
            throw new IllegalStateException("CONSENT_TRANSITION_REFUSED");
        }

        long drainStarted = System.nanoTime();
        // Stop ingestion before draining so a full queue cannot block WebSocket threads during ASR.
        Session ended = sessionRepository.save(session.withRecordingEnded(Instant.now()));
        webSocketRegistry.closeNormally(sessionId);
        if (recordingConsumer != null) {
            recordingConsumer.finish(sessionId, session.roomId());
        }
        asrService.processRoom(sessionId, session.roomId());
        long drainLatencyMs = elapsedMillis(drainStarted);
        audit(session, AuditEventType.ASR_COMPLETED);

        List<ClinicalMetric> metrics =
                metricService == null
                        ? List.of()
                        : metricService.extractAndStore(
                                sessionId,
                                session.species(),
                                transcriptStore.findBySessionId(sessionId));
        long synthesisStarted = System.nanoTime();
        SoapDraft draft;
        if (!transcriptStore.hasTranscript(sessionId)) {
            draft = emptyDraft(sessionId);
        } else {
            draft =
                    RoomSynthesisContext.execute(
                            session.roomId(), () -> synthesisService.synthesize(sessionId));
        }
        long timeToSoapMs = elapsedMillis(synthesisStarted);
        audit(session, AuditEventType.SOAP_SYNTHESIZED);
        return new RecordingEndResult(
                sessionId, ended.recordingState(), drainLatencyMs, timeToSoapMs, draft, metrics);
    }

    private SoapDraft emptyDraft(UUID sessionId) {
        return draftRepository
                .findBySessionId(sessionId)
                .orElseGet(() ->
                        draftRepository.save(
                                new SoapDraft(
                                        UUID.randomUUID(),
                                        sessionId,
                                        "",
                                        "",
                                        "",
                                        "",
                                        false,
                                        null,
                                        0,
                                        Instant.now())));
    }

    private Session getSession(UUID sessionId) {
        return sessionRepository
                .findById(sessionId)
                .orElseThrow(() -> new SessionNotFoundException("Session not found: " + sessionId));
    }

    private void audit(Session session, AuditEventType type) {
        auditLogWriter.write(
                new AuditEvent(
                        UUID.randomUUID(),
                        Instant.now(),
                        session.sessionId(),
                        type,
                        null,
                        null,
                        "SUCCESS",
                        session.consentClauseVersion()));
    }

    private long elapsedMillis(long started) {
        return TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - started);
    }
}
