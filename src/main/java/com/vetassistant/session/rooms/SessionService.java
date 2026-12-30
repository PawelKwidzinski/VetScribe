package com.vetassistant.session.rooms;

import java.time.Instant;
import java.util.UUID;

/** Volatile session creation, retrieval and recording transitions. */
public class SessionService {
    private final SessionRepository repository;
    private final TabLeaseService leases;
    private final RoomContextRegistry contexts;

    public SessionService(SessionRepository repository) {
        this(repository, null, null);
    }

    public SessionService(SessionRepository repository, TabLeaseService leases) {
        this(repository, leases, null);
    }

    public SessionService(
            SessionRepository repository, TabLeaseService leases, RoomContextRegistry contexts) {
        this.repository = repository;
        this.leases = leases;
        this.contexts = contexts;
    }

    /**
     * Legacy creation remains compatible with the existing two-field API. Supplying a lease token
     * through the overload binds the new volatile session to that exact room lease.
     */
    public Session create(int roomId, Species species) {
        return create(roomId, species, null);
    }

    public Session create(int roomId, Species species, UUID leaseToken) {
        RoomContextRegistry.validateRoomId(roomId);
        if (leaseToken != null) {
            if (leases == null) {
                throw new IllegalArgumentException("LEASE_VALIDATION_UNAVAILABLE");
            }
            TabLease lease =
                    leases.find(roomId).orElseThrow(() -> new RoomLeaseNotFoundException(roomId));
            if (!lease.leaseToken().equals(leaseToken)) {
                throw new RoomLockedException(lease);
            }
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
                        leaseToken,
                        null,
                        null,
                        false);
        Session saved = repository.save(session);
        if (contexts != null) {
            contexts.update(
                    roomId,
                    context ->
                            new RoomContext(
                                    roomId,
                                    saved.sessionId(),
                                    context.synthesisQueuePosition(),
                                    context.tabLeaseToken(),
                                    context.tabLocked()));
        }
        return saved;
    }

    public Session create(CreateSessionRequest request) {
        return create(request.roomId(), request.species(), request.leaseToken());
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
