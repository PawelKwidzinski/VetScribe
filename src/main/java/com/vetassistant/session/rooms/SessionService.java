package com.vetassistant.session.rooms;

import java.time.Instant;
import java.util.UUID;

/** Volatile session creation, retrieval and recording transitions. */
public class SessionService {
    private final SessionRepository repository;

    public SessionService(SessionRepository repository) {
        this.repository = repository;
    }

    public Session create(int roomId, Species species) {
        if (roomId < 1 || roomId > 3) {
            throw new IllegalArgumentException("roomId must be between 1 and 3");
        }
        Session session =
                new Session(
                        UUID.randomUUID(),
                        roomId,
                        species,
                        ConsentState.AWAITING_CONSENT,
                        null,
                        null,
                        false,
                        null,
                        RecordingState.ENDED,
                        null,
                        null,
                        null,
                        false);
        return repository.save(session);
    }

    public Session get(UUID sessionId) {
        return repository
                .findById(sessionId)
                .orElseThrow(() -> new SessionNotFoundException("Session not found: " + sessionId));
    }

    public Session updateSpecies(UUID sessionId, Species species) {
        if (species == null) {
            throw new SpeciesInvalidException("SPECIES_INVALID");
        }
        return repository.save(get(sessionId).withSpecies(species));
    }

    public Session startRecording(UUID sessionId) {
        Session session = get(sessionId);
        if (session.consentState() != ConsentState.CONSENT_GRANTED) {
            throw new ConsentRequiredException("CONSENT_REQUIRED");
        }
        if (session.recordingState() != RecordingState.ENDED) {
            throw new IllegalStateException("CONSENT_TRANSITION_REFUSED");
        }
        return repository.save(session.withRecordingStarted(Instant.now()));
    }
}
