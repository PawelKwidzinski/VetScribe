package com.vetassistant.session.rooms;

import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Volatile session storage; no database or persistent clinical state. */
public class SessionRepository {
    private final ConcurrentHashMap<UUID, Session> sessions = new ConcurrentHashMap<>();

    public Session save(Session session) {
        sessions.put(session.sessionId(), session);
        return session;
    }

    public Optional<Session> findById(UUID sessionId) {
        return Optional.ofNullable(sessions.get(sessionId));
    }
}
