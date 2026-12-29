package com.vetassistant.session.rooms;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/** Volatile transcript index used by synthesis and clinician-only guards. */
public class TranscriptRepository {
    private final ConcurrentHashMap<UUID, List<String>> transcripts = new ConcurrentHashMap<>();

    public void addSegment(UUID sessionId, String text) {
        transcripts.computeIfAbsent(sessionId, ignored -> new CopyOnWriteArrayList<>()).add(text);
    }

    public boolean hasTranscript(UUID sessionId) {
        List<String> segments = transcripts.get(sessionId);
        return segments != null && !segments.isEmpty();
    }

    public List<String> getSegments(UUID sessionId) {
        return List.copyOf(transcripts.getOrDefault(sessionId, List.of()));
    }
}
