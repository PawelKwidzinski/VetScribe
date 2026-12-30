package com.vetassistant.asrorchestration;

import com.vetassistant.privacy.RamPurgeable;
import com.vetassistant.session.rooms.RoomAudioRingBufferRegistry;
import com.vetassistant.session.rooms.SessionBufferRegistry;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Drains an isolated per-room PCM queue and emits speech segments for ASR. */
public final class PerRoomVadPipeline implements RamPurgeable {
    private static final int SAMPLE_RATE = 16_000;
    private final RoomAudioRingBufferRegistry rooms;
    private final VadSegmenter segmenter;
    private final SessionBufferRegistry bufferRegistry;
    private final Map<Integer, List<byte[]>> lastDrained = new ConcurrentHashMap<>();
    private final Set<UUID> registeredSessions = ConcurrentHashMap.newKeySet();

    public PerRoomVadPipeline(RoomAudioRingBufferRegistry rooms, VadSegmenter segmenter) {
        this(rooms, segmenter, null);
    }

    public PerRoomVadPipeline(
            RoomAudioRingBufferRegistry rooms,
            VadSegmenter segmenter,
            SessionBufferRegistry bufferRegistry) {
        this.rooms = Objects.requireNonNull(rooms, "rooms");
        this.segmenter = Objects.requireNonNull(segmenter, "segmenter");
        this.bufferRegistry = bufferRegistry;
    }

    public List<SpeechSegment> drain(UUID sessionId, int roomId) {
        if (bufferRegistry != null && registeredSessions.add(sessionId)) {
            bufferRegistry.register(sessionId, () -> clear(roomId));
        }
        return drain(roomId);
    }

    public List<SpeechSegment> drain(int roomId) {
        List<byte[]> frames = rooms.get(roomId).drain();
        lastDrained.put(roomId, frames);
        if (frames.isEmpty()) {
            return List.of();
        }
        int length = frames.stream().mapToInt(frame -> frame.length).sum();
        byte[] pcm = new byte[length];
        int offset = 0;
        for (byte[] frame : frames) {
            System.arraycopy(frame, 0, pcm, offset, frame.length);
            offset += frame.length;
        }
        return segmenter.segment(pcm, SAMPLE_RATE);
    }

    public void requeue(int roomId) {
        List<byte[]> frames = lastDrained.remove(roomId);
        if (frames != null) {
            rooms.get(roomId).requeue(frames);
        }
    }

    public int pendingCount(int roomId) {
        return rooms.get(roomId).queuePendingCount();
    }

    /** Purges both queued PCM and frames retained for a possible sidecar requeue. */
    public void clear(int roomId) {
        lastDrained.remove(roomId);
        rooms.get(roomId).clear();
    }

    /** Clears every room's volatile PCM state. */
    @Override
    public void clear() {
        lastDrained.clear();
        registeredSessions.clear();
        for (int roomId = 1; roomId <= 3; roomId++) {
            rooms.get(roomId).clear();
        }
    }
}
