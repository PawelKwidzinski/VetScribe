package com.vetassistant.consent;

import com.vetassistant.privacy.AuditEvent;
import com.vetassistant.privacy.AuditEventType;
import com.vetassistant.privacy.AuditLogWriter;
import com.vetassistant.session.rooms.ConsentState;
import com.vetassistant.session.rooms.Session;
import com.vetassistant.session.rooms.SessionNotFoundException;
import com.vetassistant.session.rooms.SessionRepository;
import java.time.Instant;
import java.util.UUID;

/** Registers consent in volatile state and writes anonymized audit evidence. */
public class ConsentService {
    private final SessionRepository sessionRepository;
    private final AuditLogWriter auditLogWriter;

    public ConsentService(SessionRepository sessionRepository, AuditLogWriter auditLogWriter) {
        this.sessionRepository = sessionRepository;
        this.auditLogWriter = auditLogWriter;
    }

    public Session register(UUID sessionId, ConsentRegistrationRequest request) {
        if (!"v1.3".equals(request.clauseVersion()) || !request.consentConfirmed()) {
            throw new ConsentClauseInvalidException("CONSENT_CLAUSE_INVALID");
        }
        Session session =
                sessionRepository
                        .findById(sessionId)
                        .orElseThrow(() ->
                                new SessionNotFoundException("Session not found: " + sessionId));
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
}
