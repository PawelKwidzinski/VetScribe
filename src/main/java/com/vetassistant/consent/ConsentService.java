package com.vetassistant.consent;

import com.vetassistant.privacy.AuditEvent;
import com.vetassistant.privacy.AuditEventType;
import com.vetassistant.privacy.AuditLogWriter;
import com.vetassistant.privacy.RamPurgeResult;
import com.vetassistant.session.rooms.ConsentState;
import com.vetassistant.session.rooms.Session;
import com.vetassistant.session.rooms.SessionBufferRegistry;
import com.vetassistant.session.rooms.SessionNotFoundException;
import com.vetassistant.session.rooms.SessionRepository;
import com.vetassistant.session.rooms.WebSocketSessionRegistry;
import java.time.Instant;
import java.util.UUID;

/** Registers and revokes consent with volatile state and anonymized audit evidence. */
public class ConsentService {
    private final SessionRepository sessionRepository;
    private final AuditLogWriter auditLogWriter;
    private final SessionBufferRegistry bufferRegistry;
    private final WebSocketSessionRegistry webSocketRegistry;

    public ConsentService(
            SessionRepository sessionRepository,
            AuditLogWriter auditLogWriter,
            SessionBufferRegistry bufferRegistry,
            WebSocketSessionRegistry webSocketRegistry) {
        this.sessionRepository = sessionRepository;
        this.auditLogWriter = auditLogWriter;
        this.bufferRegistry = bufferRegistry;
        this.webSocketRegistry = webSocketRegistry;
    }

    public Session register(UUID sessionId, ConsentRegistrationRequest request) {
        if (!"v1.3".equals(request.clauseVersion()) || !request.consentConfirmed()) {
            throw new ConsentClauseInvalidException("CONSENT_CLAUSE_INVALID");
        }
        Session session = getSession(sessionId);
        if (session.consentState() != ConsentState.AWAITING_CONSENT) {
            throw new IllegalStateException("CONSENT_TRANSITION_REFUSED");
        }
        Session updated = sessionRepository.save(session.withConsentGranted(Instant.now()));
        auditLogWriter.write(
                new AuditEvent(
                        UUID.randomUUID(),
                        Instant.now(),
                        sessionId,
                        AuditEventType.CONSENT_GRANTED,
                        null,
                        null,
                        "SUCCESS",
                        "v1.3"));
        return updated;
    }

    public ConsentRevokeResult revoke(UUID sessionId) {
        Session session = getSession(sessionId);
        if (session.consentState() != ConsentState.CONSENT_GRANTED) {
            throw new IllegalStateException("CONSENT_TRANSITION_REFUSED");
        }
        RamPurgeResult purge = bufferRegistry.purge(sessionId);
        webSocketRegistry.close(sessionId);
        Session updated = sessionRepository.save(session.withConsentRevoked(Instant.now()));
        auditLogWriter.write(
                new AuditEvent(
                        UUID.randomUUID(),
                        Instant.now(),
                        sessionId,
                        AuditEventType.CONSENT_REVOKED,
                        null,
                        null,
                        "SUCCESS",
                        "v1.3"));
        auditLogWriter.write(AuditEvent.ramPurgedSuccess(sessionId, purge));
        return new ConsentRevokeResult(
                sessionId,
                updated.consentState(),
                updated.recordingState(),
                purge.purgeLatencyMs(),
                "RAM_PURGED_SUCCESS",
                "RODO Art. 17",
                true);
    }

    private Session getSession(UUID sessionId) {
        return sessionRepository
                .findById(sessionId)
                .orElseThrow(() -> new SessionNotFoundException("Session not found: " + sessionId));
    }
}
