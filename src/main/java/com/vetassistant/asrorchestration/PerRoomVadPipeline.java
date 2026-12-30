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
    private final Map<Integer, StreamingSileroVadSegmenter> streamingSegmenters =
            new ConcurrentHashMap<>();
    private final Set<UUID> registeredSessions = ConcurrentHashMap.newKeySet();
    private final VadProbabilitySourceProvider streamingProbabilitySources;

    public PerRoomVadPipeline(RoomAudioRingBufferRegistry rooms, VadSegmenter segmenter) {
        this(rooms, segmenter, null, null);
    }

    public PerRoomVadPipeline(
            RoomAudioRingBufferRegistry rooms,
            VadSegmenter segmenter,
            SessionBufferRegistry bufferRegistry) {
        this(rooms, segmenter, bufferRegistry, null);
    }

    public PerRoomVadPipeline(
            RoomAudioRingBufferRegistry rooms,
            VadSegmenter segmenter,
            SessionBufferRegistry bufferRegistry,
            VadProbabilitySourceProvider streamingProbabilitySources) {
        this.rooms = Objects.requireNonNull(rooms, "rooms");
        this.segmenter = Objects.requireNonNull(segmenter, "segmenter");
        this.bufferRegistry = bufferRegistry;
        this.streamingProbabilitySources = streamingProbabilitySources;
    }

    public List<SpeechSegment> drain(UUID sessionId, int roomId) {
        registerSession(sessionId, roomId);
        return drain(roomId);
    }

    public List<SpeechSegment> drain(int roomId) {
        List<byte[]> frames = rooms.get(roomId).drain();
        lastDrained.put(roomId, frames);
        if (frames.isEmpty()) {
            return List.of();
        }
        return segmenter.segment(join(frames), SAMPLE_RATE);
    }

    /** Drains live PCM into the stateful VAD stream without holding it during inference. */
    public List<SpeechSegment> drainLive(UUID sessionId, int roomId) {
        registerSession(sessionId, roomId);
        List<byte[]> frames = rooms.get(roomId).drain();
        lastDrained.put(roomId, frames);
        if (frames.isEmpty()) {
            return List.of();
        }
        return streamingSegmenter(roomId).segmentLive(join(frames), SAMPLE_RATE);
    }

    /** Drains the final PCM chunk and flushes the trailing speech tail. */
    public List<SpeechSegment> finishLive(UUID sessionId, int roomId) {
        List<SpeechSegment> result = new java.util.ArrayList<>(drainLive(sessionId, roomId));
        StreamingSileroVadSegmenter stream = streamingSegmenters.remove(roomId);
        if (stream != null) {
            result.addAll(stream.finish(new byte[0], SAMPLE_RATE));
            stream.close();
        }
        return List.copyOf(result);
    }

    private StreamingSileroVadSegmenter streamingSegmenter(int roomId) {
        if (streamingProbabilitySources == null) {
            throw new IllegalStateException(
                    "Streaming Silero VAD source provider is not configured");
        }
        return streamingSegmenters.computeIfAbsent(
                roomId,
                ignored -> new StreamingSileroVadSegmenter(streamingProbabilitySources.get()));
    }

    private void registerSession(UUID sessionId, int roomId) {
        if (bufferRegistry != null && registeredSessions.add(sessionId)) {
            bufferRegistry.register(sessionId, () -> clear(roomId));
        }
    }

    private static byte[] join(List<byte[]> frames) {
        int length = frames.stream().mapToInt(frame -> frame.length).sum();
        byte[] pcm = new byte[length];
        int offset = 0;
        for (byte[] frame : frames) {
            System.arraycopy(frame, 0, pcm, offset, frame.length);
            offset += frame.length;
        }
        return pcm;
    }

    public void requeue(int roomId) {
        StreamingSileroVadSegmenter stream = streamingSegmenters.remove(roomId);
        if (stream != null) {
            stream.close();
        }
        List<byte[]> frames = lastDrained.remove(roomId);
        if (frames != null) {
            rooms.get(roomId).requeue(frames);
        }
    }

    public int pendingCount(int roomId) {
        return rooms.get(roomId).queuePendingCount();
    }

    /** Purges queued PCM, retained frames, and the stateful VAD stream for one room. */
    public void clear(int roomId) {
        lastDrained.remove(roomId);
        StreamingSileroVadSegmenter stream = streamingSegmenters.remove(roomId);
        rooms.get(roomId).clear();
        if (stream != null) {
            stream.close();
        }
    }

    /** Clears every room's volatile PCM and VAD state. */
    @Override
    public void clear() {
        registeredSessions.clear();
        for (int roomId = 1; roomId <= 3; roomId++) {
            clear(roomId);
        }
    }
}
