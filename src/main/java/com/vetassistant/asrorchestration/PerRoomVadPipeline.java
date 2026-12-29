package com.vetassistant.asrorchestration;

import com.vetassistant.session.rooms.RoomAudioRingBufferRegistry;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

/** Drains an isolated per-room PCM queue and emits speech segments for ASR. */
public final class PerRoomVadPipeline {
    private static final int SAMPLE_RATE = 16_000;
    private final RoomAudioRingBufferRegistry rooms;
    private final VadSegmenter segmenter;
    private final Map<Integer, List<byte[]>> lastDrained = new ConcurrentHashMap<>();

    public PerRoomVadPipeline(RoomAudioRingBufferRegistry rooms, VadSegmenter segmenter) {
        this.rooms = Objects.requireNonNull(rooms, "rooms");
        this.segmenter = Objects.requireNonNull(segmenter, "segmenter");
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
}
