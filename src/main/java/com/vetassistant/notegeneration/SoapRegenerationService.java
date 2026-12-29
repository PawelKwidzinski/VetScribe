package com.vetassistant.notegeneration;

import com.vetassistant.asrorchestration.AsrTranscriptStore;
import com.vetassistant.session.rooms.Session;
import com.vetassistant.session.rooms.SessionNotFoundException;
import com.vetassistant.session.rooms.SessionRepository;
import com.vetassistant.session.rooms.TranscriptRepository;
import java.util.Objects;
import java.util.UUID;

/** Re-runs grounded SOAP synthesis with clinician-only and approval guards. */
public class SoapRegenerationService {
    private final SessionRepository sessionRepository;
    private final TranscriptRepository compatibilityRepository;
    private final AsrTranscriptStore transcriptStore;
    private final SoapSynthesisService synthesisService;

    /** Legacy constructor; regeneration requires an explicitly configured synthesis service. */
    public SoapRegenerationService(
            SessionRepository sessionRepository,
            TranscriptRepository transcriptRepository,
            SoapDraftRepository draftRepository) {
        this.sessionRepository = Objects.requireNonNull(sessionRepository, "sessionRepository");
        this.compatibilityRepository =
                Objects.requireNonNull(transcriptRepository, "transcriptRepository");
        this.transcriptStore = null;
        this.synthesisService = null;
        Objects.requireNonNull(draftRepository, "draftRepository");
    }

    public SoapRegenerationService(
            SessionRepository sessionRepository,
            AsrTranscriptStore transcriptStore,
            SoapDraftRepository draftRepository,
            SoapSynthesisService synthesisService) {
        this.sessionRepository = Objects.requireNonNull(sessionRepository, "sessionRepository");
        this.compatibilityRepository = null;
        this.transcriptStore = Objects.requireNonNull(transcriptStore, "transcriptStore");
        this.synthesisService = Objects.requireNonNull(synthesisService, "synthesisService");
        Objects.requireNonNull(draftRepository, "draftRepository");
    }

    public SoapDraft regenerate(UUID sessionId) {
        Session session = getSession(sessionId);
        if (session.isApproved()) {
            throw new SoapApprovedLockedException("SOAP_APPROVED_LOCKED");
        }
        boolean hasTranscript =
                transcriptStore != null
                        ? transcriptStore.hasTranscript(sessionId)
                        : compatibilityRepository.hasTranscript(sessionId);
        if (session.clinicianOnly() && !hasTranscript) {
            throw new ClinicianNoteNoTranscriptException("CLINICIAN_NOTE_NO_TRANSCRIPT");
        }
        if (synthesisService == null) {
            throw new IllegalStateException("SOAP_SYNTHESIS_NOT_CONFIGURED");
        }
        return synthesisService.synthesize(sessionId);
    }

    private Session getSession(UUID sessionId) {
        return sessionRepository
                .findById(sessionId)
                .orElseThrow(() -> new SessionNotFoundException("Session not found: " + sessionId));
    }
}
