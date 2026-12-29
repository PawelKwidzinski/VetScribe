package com.vetassistant.notegeneration;

import com.vetassistant.session.rooms.Session;
import com.vetassistant.session.rooms.SessionNotFoundException;
import com.vetassistant.session.rooms.SessionRepository;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** Retrieves and edits SOAP drafts exclusively in volatile server-side RAM. */
public class SoapDraftService {
    private final SessionRepository sessionRepository;
    private final SoapDraftRepository draftRepository;

    public SoapDraftService(
            SessionRepository sessionRepository, SoapDraftRepository draftRepository) {
        this.sessionRepository = Objects.requireNonNull(sessionRepository, "sessionRepository");
        this.draftRepository = Objects.requireNonNull(draftRepository, "draftRepository");
    }

    public SoapDraft getDraft(UUID sessionId) {
        getSession(sessionId);
        return draftRepository
                .findBySessionId(sessionId)
                .orElseThrow(() -> new SoapDraftNotFoundException(sessionId));
    }

    public SoapDraft editDraft(UUID sessionId, SoapEditRequest request) {
        Session session = getSession(sessionId);
        if (session.isApproved()) {
            throw new SoapApprovedLockedException("SOAP_APPROVED_LOCKED");
        }
        SoapDraft previous =
                draftRepository
                        .findBySessionId(sessionId)
                        .orElseThrow(() -> new SoapDraftNotFoundException(sessionId));
        if (previous.approved()) {
            throw new SoapApprovedLockedException("SOAP_APPROVED_LOCKED");
        }
        if (request == null || !request.hasEdits()) {
            throw new SoapEditInvalidException();
        }

        Instant modifiedAt = Instant.now();
        if (!modifiedAt.isAfter(previous.lastModifiedAt())) {
            modifiedAt = previous.lastModifiedAt().plusNanos(1);
        }
        return draftRepository.save(
                new SoapDraft(
                        previous.draftId(),
                        sessionId,
                        request.sectionS() != null ? request.sectionS() : previous.sectionS(),
                        request.sectionO() != null ? request.sectionO() : previous.sectionO(),
                        request.sectionA() != null ? request.sectionA() : previous.sectionA(),
                        request.sectionP() != null ? request.sectionP() : previous.sectionP(),
                        previous.approved(),
                        previous.approvedTimestamp(),
                        previous.revisionCount() + 1,
                        modifiedAt));
    }

    private Session getSession(UUID sessionId) {
        return sessionRepository
                .findById(sessionId)
                .orElseThrow(() -> new SessionNotFoundException("Session not found: " + sessionId));
    }
}
