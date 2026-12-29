package com.vetassistant.notegeneration;

import com.vetassistant.session.rooms.SessionBufferRegistry;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Volatile SOAP draft storage with session-scoped purge registration. */
public class SoapDraftRepository {
    private final ConcurrentHashMap<UUID, SoapDraft> drafts = new ConcurrentHashMap<>();
    private final SessionBufferRegistry bufferRegistry;
    private final Set<UUID> registered = ConcurrentHashMap.newKeySet();

    public SoapDraftRepository() {
        this(null);
    }

    public SoapDraftRepository(SessionBufferRegistry bufferRegistry) {
        this.bufferRegistry = bufferRegistry;
    }

    public SoapDraft save(SoapDraft draft) {
        drafts.put(draft.sessionId(), draft);
        registerForPurge(draft.sessionId());
        return draft;
    }

    public Optional<SoapDraft> findBySessionId(UUID sessionId) {
        return Optional.ofNullable(drafts.get(sessionId));
    }

    public void clearSession(UUID sessionId) {
        drafts.remove(sessionId);
        registered.remove(sessionId);
    }

    public void clear() {
        drafts.clear();
        registered.clear();
    }

    private void registerForPurge(UUID sessionId) {
        if (bufferRegistry != null && registered.add(sessionId)) {
            bufferRegistry.register(sessionId, () -> clearSession(sessionId));
        }
    }
}
