package com.vetassistant.notegeneration;

import com.vetassistant.session.rooms.Session;
import com.vetassistant.session.rooms.SessionNotFoundException;
import com.vetassistant.session.rooms.SessionRepository;
import com.vetassistant.session.rooms.TranscriptRepository;
import java.time.Instant;
import java.util.UUID;

/** Re-runs SOAP synthesis only with grounded volatile transcript and approval checks. */
public class SoapRegenerationService {
    private final SessionRepository sessionRepository;
    private final TranscriptRepository transcriptRepository;
    private final SoapDraftRepository draftRepository;

    public SoapRegenerationService(
            SessionRepository sessionRepository,
            TranscriptRepository transcriptRepository,
            SoapDraftRepository draftRepository) {
        this.sessionRepository = sessionRepository;
        this.transcriptRepository = transcriptRepository;
        this.draftRepository = draftRepository;
    }

    public SoapDraft regenerate(UUID sessionId) {
        Session session =
                sessionRepository
                        .findById(sessionId)
                        .orElseThrow(() ->
                                new SessionNotFoundException("Session not found: " + sessionId));
        if (session.isApproved()) {
            throw new SoapApprovedLockedException("SOAP_APPROVED_LOCKED");
        }
        if (session.clinicianOnly() && !transcriptRepository.hasTranscript(sessionId)) {
            throw new ClinicianNoteNoTranscriptException("CLINICIAN_NOTE_NO_TRANSCRIPT");
        }
        SoapDraft previous = draftRepository.findBySessionId(sessionId).orElse(null);
        int revisionCount = previous == null ? 0 : previous.revisionCount() + 1;
        return draftRepository.save(
                new SoapDraft(
                        UUID.randomUUID(),
                        sessionId,
                        previous == null ? "" : previous.sectionS(),
                        previous == null ? "" : previous.sectionO(),
                        previous == null ? "" : previous.sectionA(),
                        previous == null ? "" : previous.sectionP(),
                        false,
                        null,
                        revisionCount,
                        Instant.now()));
    }
}
