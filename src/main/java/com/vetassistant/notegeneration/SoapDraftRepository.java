package com.vetassistant.notegeneration;

import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Volatile SOAP draft storage. */
public class SoapDraftRepository {
    private final ConcurrentHashMap<UUID, SoapDraft> drafts = new ConcurrentHashMap<>();

    public SoapDraft save(SoapDraft draft) {
        drafts.put(draft.sessionId(), draft);
        return draft;
    }

    public Optional<SoapDraft> findBySessionId(UUID sessionId) {
        return Optional.ofNullable(drafts.get(sessionId));
    }

    public void clearSession(UUID sessionId) {
        drafts.remove(sessionId);
    }

    public void clear() {
        drafts.clear();
    }
}
