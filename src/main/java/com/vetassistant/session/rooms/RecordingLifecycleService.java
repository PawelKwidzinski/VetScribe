package com.vetassistant.session.rooms;

import com.vetassistant.privacy.AuditEvent;
import com.vetassistant.privacy.AuditLogWriter;
import com.vetassistant.privacy.RamPurgeResult;
import java.time.Instant;
import java.util.UUID;

/** End/cancel lifecycle with deterministic volatile-buffer cleanup. */
public class RecordingLifecycleService {
    private final SessionRepository repository;
    private final RoomAudioRingBufferRegistry rooms;
    private final SessionBufferRegistry bufferRegistry;
    private final WebSocketSessionRegistry webSocketRegistry;
    private final AuditLogWriter auditLogWriter;

    public RecordingLifecycleService(
            SessionRepository repository,
            RoomAudioRingBufferRegistry rooms,
            SessionBufferRegistry bufferRegistry,
            WebSocketSessionRegistry webSocketRegistry,
            AuditLogWriter auditLogWriter) {
        this.repository = repository;
        this.rooms = rooms;
        this.bufferRegistry = bufferRegistry;
        this.webSocketRegistry = webSocketRegistry;
        this.auditLogWriter = auditLogWriter;
    }

    public Session endRecording(UUID sessionId) {
        Session session = get(sessionId);
        if (session.consentState() != ConsentState.CONSENT_GRANTED
                || session.recordingState() != RecordingState.RECORDING) {
            throw new IllegalStateException("CONSENT_TRANSITION_REFUSED");
        }
        rooms.get(session.roomId()).drain();
        return repository.save(session.withRecordingEnded(Instant.now()));
    }

    public Session cancelRecording(UUID sessionId) {
        Session session = get(sessionId);
        RamPurgeResult purge = bufferRegistry.purge(sessionId);
        webSocketRegistry.close(sessionId);
        Session updated = repository.save(session.withRecordingCancelled(Instant.now()));
        auditLogWriter.write(AuditEvent.ramPurgedSuccess(sessionId, purge));
        return updated;
    }

    private Session get(UUID sessionId) {
        return repository
                .findById(sessionId)
                .orElseThrow(() -> new SessionNotFoundException("Session not found: " + sessionId));
    }
}
