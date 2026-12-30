package com.vetassistant.session.rooms;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

/** Volatile session storage; no database or persistent clinical state. */
public class SessionRepository {
    private final ConcurrentHashMap<UUID, Session> sessions = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<Integer, UUID> activeSessions = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<UUID, Long> creationOrder = new ConcurrentHashMap<>();
    private final AtomicLong sequence = new AtomicLong();

    public Session save(Session session) {
        sessions.put(session.sessionId(), session);
        long order =
                creationOrder.computeIfAbsent(
                        session.sessionId(), ignored -> sequence.incrementAndGet());
        UUID currentId = activeSessions.get(session.roomId());
        if (currentId == null || creationOrder.getOrDefault(currentId, 0L) <= order) {
            activeSessions.put(session.roomId(), session.sessionId());
        }
        return session;
    }

    public Optional<Session> findById(UUID sessionId) {
        return Optional.ofNullable(sessions.get(sessionId));
    }

    public List<Session> findByRoomId(int roomId) {
        RoomContextRegistry.validateRoomId(roomId);
        return sessions.values().stream()
                .filter(session -> session.roomId() == roomId)
                .sorted(sessionComparator())
                .toList();
    }

    /** Returns the current visit for a room, preferring the explicitly tracked active session. */
    public Optional<Session> findActiveByRoomId(int roomId) {
        RoomContextRegistry.validateRoomId(roomId);
        UUID activeId = activeSessions.get(roomId);
        if (activeId != null) {
            Optional<Session> active = findById(activeId);
            if (active.isPresent()) {
                return active;
            }
        }
        return sessions.values().stream()
                .filter(session -> session.roomId() == roomId)
                .max(
                        Comparator.comparing(
                                session -> creationOrder.getOrDefault(session.sessionId(), 0L)));
    }

    /** Atomically changes only the active session's lease token. */
    public Optional<Session> updateActiveLeaseToken(int roomId, UUID leaseToken) {
        return updateActiveLeaseToken(roomId, null, leaseToken);
    }

    /** Compare-and-swap variant used by lease takeover to avoid overwriting a newer capability. */
    public Optional<Session> updateActiveLeaseToken(
            int roomId, UUID expectedLeaseToken, UUID leaseToken) {
        Optional<Session> active = findActiveByRoomId(roomId);
        if (active.isEmpty()) {
            return Optional.empty();
        }
        AtomicReference<Session> updated = new AtomicReference<>();
        sessions.computeIfPresent(
                active.orElseThrow().sessionId(),
                (ignored, current) -> {
                    if (current.roomId() != roomId
                            || (expectedLeaseToken != null
                                    && current.leaseToken() != null
                                    && !expectedLeaseToken.equals(current.leaseToken()))) {
                        return current;
                    }
                    Session next = current.withLeaseToken(leaseToken);
                    updated.set(next);
                    return next;
                });
        return Optional.ofNullable(updated.get());
    }

    /** Clears a released capability only if it still belongs to the active session. */
    public Optional<Session> clearActiveLeaseToken(int roomId, UUID expectedLeaseToken) {
        Optional<Session> active = findActiveByRoomId(roomId);
        if (active.isEmpty()) {
            return Optional.empty();
        }
        AtomicReference<Session> updated = new AtomicReference<>();
        sessions.computeIfPresent(
                active.orElseThrow().sessionId(),
                (ignored, current) -> {
                    if (current.roomId() != roomId
                            || !java.util.Objects.equals(
                                    current.leaseToken(), expectedLeaseToken)) {
                        return current;
                    }
                    Session next = current.withLeaseToken(null);
                    updated.set(next);
                    return next;
                });
        return Optional.ofNullable(updated.get());
    }

    public boolean isOccupied(Session session) {
        return session.recordingState() != RecordingState.CANCELLED
                && session.recordingState() != RecordingState.PURGED
                && session.recordingState() != RecordingState.APPROVED;
    }

    private Comparator<Session> sessionComparator() {
        return Comparator.comparing(
                        Session::startedAt, Comparator.nullsFirst(Comparator.naturalOrder()))
                .thenComparing(Session::sessionId);
    }
}
