package com.vetassistant.consent;

import com.vetassistant.privacy.AuditEvent;
import com.vetassistant.privacy.AuditEventType;
import com.vetassistant.privacy.AuditLogWriter;
import com.vetassistant.session.rooms.ClinicianNoteRequest;
import com.vetassistant.session.rooms.ConsentState;
import com.vetassistant.session.rooms.RecordingState;
import com.vetassistant.session.rooms.Session;
import com.vetassistant.session.rooms.SessionRepository;
import java.time.Instant;
import java.util.UUID;

/** Creates the clinician-only post-visit exception without owner-audio consent. */
public class ClinicianNoteService {
    private final SessionRepository sessionRepository;
    private final AuditLogWriter auditLogWriter;

    public ClinicianNoteService(
            SessionRepository sessionRepository, AuditLogWriter auditLogWriter) {
        this.sessionRepository = sessionRepository;
        this.auditLogWriter = auditLogWriter;
    }

    public Session create(ClinicianNoteRequest request) {
        Session session =
                new Session(
                        UUID.randomUUID(),
                        request.roomId(),
                        request.species(),
                        ConsentState.CONSENT_REVOKED,
                        null,
                        null,
                        true,
                        null,
                        RecordingState.AWAITING_APPROVAL,
                        request.leaseToken(),
                        null,
                        null,
                        false);
        Session saved = sessionRepository.save(session);
        auditLogWriter.write(
                new AuditEvent(
                        UUID.randomUUID(),
                        Instant.now(),
                        saved.sessionId(),
                        AuditEventType.CLINICIAN_NOTE_STARTED,
                        null,
                        null,
                        "SUCCESS",
                        null));
        return saved;
    }
}
