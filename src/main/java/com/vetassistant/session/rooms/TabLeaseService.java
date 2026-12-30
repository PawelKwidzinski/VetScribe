package com.vetassistant.session.rooms;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * Volatile single-session tab leases. Tokens are capabilities for an anonymous tab, not accounts.
 * All mutations are serialized per service instance so takeover and release are atomic.
 */
@Component
public class TabLeaseService {
    private final SessionRepository sessions;
    private final RoomContextRegistry contexts;
    private final ConcurrentHashMap<Integer, TabLease> leases = new ConcurrentHashMap<>();

    /** Convenience constructor for isolated unit tests. */
    public TabLeaseService() {
        this(new SessionRepository(), new RoomContextRegistry());
    }

    @Autowired
    public TabLeaseService(SessionRepository sessions, RoomContextRegistry contexts) {
        this.sessions = Objects.requireNonNull(sessions, "sessions");
        this.contexts = Objects.requireNonNull(contexts, "contexts");
    }

    public synchronized TabLease acquire(int roomId, UUID holderTabToken) {
        return acquire(roomId, holderTabToken, null);
    }

    public synchronized TabLease acquire(
            int roomId, UUID holderTabToken, UUID requestedLeaseToken) {
        RoomContextRegistry.validateRoomId(roomId);
        Objects.requireNonNull(holderTabToken, "holderTabToken");
        TabLease current = leases.get(roomId);
        if (current != null) {
            // Retrying with the same anonymous tab is idempotent; another tab is always blocked.
            if (current.holderTabToken().equals(holderTabToken)
                    && (requestedLeaseToken == null
                            || requestedLeaseToken.equals(current.leaseToken()))) {
                return current;
            }
            throw new RoomLockedException(current);
        }

        UUID leaseToken = requestedLeaseToken == null ? UUID.randomUUID() : requestedLeaseToken;
        TabLease lease =
                new TabLease(
                        UUID.randomUUID(),
                        roomId,
                        leaseToken,
                        holderTabToken,
                        true,
                        true,
                        Instant.now());
        leases.put(roomId, lease);
        updateContext(roomId, leaseToken, true);
        return lease;
    }

    /**
     * Atomically replaces only the lease capability/state. Active session, transcript, audio and
     * synthesis queue state are deliberately left untouched.
     */
    public synchronized TabLease takeover(
            int roomId, UUID holderTabToken, UUID currentLeaseToken, boolean confirm) {
        RoomContextRegistry.validateRoomId(roomId);
        Objects.requireNonNull(holderTabToken, "holderTabToken");
        if (!confirm) {
            throw new IllegalArgumentException("CONFIRM_REQUIRED");
        }
        TabLease current = leases.get(roomId);
        if (current == null) {
            throw new RoomLeaseNotFoundException(roomId);
        }
        if (currentLeaseToken != null && !currentLeaseToken.equals(current.leaseToken())) {
            throw new RoomLockedException(current);
        }

        UUID newLeaseToken = UUID.randomUUID();
        TabLease updated =
                new TabLease(
                        current.leaseId(),
                        roomId,
                        newLeaseToken,
                        holderTabToken,
                        true,
                        true,
                        current.createdAt());
        leases.put(roomId, updated);
        sessions.updateActiveLeaseToken(roomId, current.leaseToken(), newLeaseToken);
        updateContext(roomId, newLeaseToken, true);
        return updated;
    }

    public TabLease takeover(int roomId, UUID holderTabToken, UUID currentLeaseToken) {
        return takeover(roomId, holderTabToken, currentLeaseToken, true);
    }

    public synchronized void release(int roomId, UUID leaseToken) {
        RoomContextRegistry.validateRoomId(roomId);
        Objects.requireNonNull(leaseToken, "leaseToken");
        TabLease current = leases.get(roomId);
        if (current == null) {
            throw new RoomLeaseNotFoundException(roomId);
        }
        if (!current.leaseToken().equals(leaseToken)) {
            throw new RoomLockedException(current);
        }
        if (!leases.remove(roomId, current)) {
            throw new RoomLockedException(current);
        }
        sessions.clearActiveLeaseToken(roomId, current.leaseToken());
        updateContext(roomId, null, false);
    }

    public Optional<TabLease> find(int roomId) {
        RoomContextRegistry.validateRoomId(roomId);
        return Optional.ofNullable(leases.get(roomId));
    }

    private void updateContext(int roomId, UUID leaseToken, boolean locked) {
        contexts.update(
                roomId,
                context ->
                        new RoomContext(
                                roomId,
                                context.activeSessionId(),
                                context.synthesisQueuePosition(),
                                leaseToken,
                                locked));
    }
}
