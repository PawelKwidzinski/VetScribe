package com.vetassistant.asrorchestration;

import com.vetassistant.session.rooms.SpeakerRole;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/** Ordered volatile transcript segments; no database or disk persistence. */
public final class AsrTranscriptStore {
    private final ConcurrentHashMap<UUID, List<TranscriptSegment>> transcripts =
            new ConcurrentHashMap<>();

    public TranscriptSegment add(UUID sessionId, int roomId, int startMs, int endMs, String text) {
        return add(sessionId, roomId, startMs, endMs, text, SpeakerRole.UNKNOWN, true);
    }

    public TranscriptSegment add(
            UUID sessionId,
            int roomId,
            int startMs,
            int endMs,
            String text,
            SpeakerRole speakerRole,
            boolean confidenceAccepted) {
        List<TranscriptSegment> segments =
                transcripts.computeIfAbsent(sessionId, ignored -> new CopyOnWriteArrayList<>());
        synchronized (segments) {
            TranscriptSegment segment =
                    new TranscriptSegment(
                            UUID.randomUUID(),
                            sessionId,
                            roomId,
                            segments.size(),
                            text,
                            startMs,
                            endMs,
                            speakerRole,
                            confidenceAccepted);
            segments.add(segment);
            return segment;
        }
    }

    public List<TranscriptSegment> findBySessionId(UUID sessionId) {
        return List.copyOf(transcripts.getOrDefault(sessionId, List.of()));
    }

    public boolean hasTranscript(UUID sessionId) {
        return !findBySessionId(sessionId).isEmpty();
    }

    public void clearSession(UUID sessionId) {
        transcripts.remove(sessionId);
    }

    public void clear() {
        transcripts.clear();
    }
}
