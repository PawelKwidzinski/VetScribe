package com.vetassistant.notegeneration;

import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Volatile, session-scoped approved export snapshots; no disk persistence. */
public class ApprovedExportSnapshotRepository {
    private final ConcurrentHashMap<UUID, ApprovedExportSnapshot> snapshots =
            new ConcurrentHashMap<>();

    public ApprovedExportSnapshot save(ApprovedExportSnapshot snapshot) {
        snapshots.put(snapshot.sessionId(), snapshot);
        return snapshot;
    }

    public Optional<ApprovedExportSnapshot> findBySessionId(UUID sessionId) {
        return Optional.ofNullable(snapshots.get(sessionId));
    }

    public boolean remove(UUID sessionId, ApprovedExportSnapshot snapshot) {
        return snapshots.remove(sessionId, snapshot);
    }
}
