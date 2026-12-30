package com.vetassistant.session.rooms;

import com.vetassistant.privacy.RamPurgeable;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/** Volatile transcript index used by synthesis and clinician-only guards. */
public class TranscriptRepository implements RamPurgeable {
    private final ConcurrentHashMap<UUID, List<String>> transcripts = new ConcurrentHashMap<>();
    private final SessionBufferRegistry bufferRegistry;
    private final Set<UUID> registeredSessions = ConcurrentHashMap.newKeySet();

    public TranscriptRepository() {
        this(null);
    }

    public TranscriptRepository(SessionBufferRegistry bufferRegistry) {
        this.bufferRegistry = bufferRegistry;
    }

    public void addSegment(UUID sessionId, String text) {
        transcripts.computeIfAbsent(sessionId, ignored -> new CopyOnWriteArrayList<>()).add(text);
        if (bufferRegistry != null && registeredSessions.add(sessionId)) {
            bufferRegistry.register(sessionId, () -> clearSession(sessionId));
        }
    }

    public boolean hasTranscript(UUID sessionId) {
        List<String> segments = transcripts.get(sessionId);
        return segments != null && !segments.isEmpty();
    }

    public List<String> getSegments(UUID sessionId) {
        return List.copyOf(transcripts.getOrDefault(sessionId, List.of()));
    }

    /** Removes every volatile transcript for one session. */
    public void clearSession(UUID sessionId) {
        transcripts.remove(sessionId);
        registeredSessions.remove(sessionId);
    }

    /** Clears all volatile transcripts without retaining a disk copy. */
    @Override
    public void clear() {
        transcripts.clear();
        registeredSessions.clear();
    }
}
