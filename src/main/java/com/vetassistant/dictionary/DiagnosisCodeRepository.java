package com.vetassistant.dictionary;

import com.vetassistant.session.rooms.SessionBufferRegistry;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/** Volatile session-scoped diagnosis storage with deterministic purge registration. */
public final class DiagnosisCodeRepository {
    private final Map<UUID, List<DiagnosisCodeEntry>> sessions = new ConcurrentHashMap<>();
    private final SessionBufferRegistry bufferRegistry;
    private final java.util.Set<UUID> registered = ConcurrentHashMap.newKeySet();

    public DiagnosisCodeRepository() {
        this(null);
    }

    public DiagnosisCodeRepository(SessionBufferRegistry bufferRegistry) {
        this.bufferRegistry = bufferRegistry;
    }

    public DiagnosisCodeEntry save(DiagnosisCodeEntry entry) {
        sessions.computeIfAbsent(entry.sessionId(), ignored -> new CopyOnWriteArrayList<>())
                .add(entry);
        registerForPurge(entry.sessionId());
        return entry;
    }

    public List<DiagnosisCodeEntry> findBySessionId(UUID sessionId) {
        return List.copyOf(sessions.getOrDefault(sessionId, List.of()));
    }

    public void clearSession(UUID sessionId) {
        sessions.remove(sessionId);
        registered.remove(sessionId);
    }

    public void clear() {
        sessions.clear();
        registered.clear();
    }

    private void registerForPurge(UUID sessionId) {
        if (bufferRegistry != null && registered.add(sessionId)) {
            bufferRegistry.register(sessionId, () -> clearSession(sessionId));
        }
    }
}
