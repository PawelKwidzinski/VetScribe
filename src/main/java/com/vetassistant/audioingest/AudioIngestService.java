package com.vetassistant.audioingest;

import com.vetassistant.session.rooms.ConsentRequiredException;
import com.vetassistant.session.rooms.ConsentState;
import com.vetassistant.session.rooms.RecordingState;
import com.vetassistant.session.rooms.RoomAudioRingBuffer;
import com.vetassistant.session.rooms.RoomAudioRingBufferRegistry;
import com.vetassistant.session.rooms.Session;
import com.vetassistant.session.rooms.SessionBufferRegistry;
import com.vetassistant.session.rooms.SessionRepository;
import java.nio.ByteBuffer;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Validates and resamples incoming PCM into isolated per-room volatile buffers. */
public class AudioIngestService {
    private final SessionRepository sessionRepository;
    private final RoomAudioRingBufferRegistry rooms;
    private final SessionBufferRegistry bufferRegistry;
    private final Set<UUID> registeredSessions = ConcurrentHashMap.newKeySet();

    public AudioIngestService(
            SessionRepository sessionRepository,
            RoomAudioRingBufferRegistry rooms,
            SessionBufferRegistry bufferRegistry) {
        this.sessionRepository = sessionRepository;
        this.rooms = rooms;
        this.bufferRegistry = bufferRegistry;
    }

    public void ingest(UUID sessionId, ByteBuffer payload) {
        Session session =
                sessionRepository
                        .findById(sessionId)
                        .orElseThrow(() -> new ConsentRequiredException("CONSENT_REQUIRED"));
        if (session.consentState() != ConsentState.CONSENT_GRANTED
                || session.recordingState() != RecordingState.RECORDING) {
            throw new ConsentRequiredException("CONSENT_REQUIRED");
        }
        if (payload.remaining() % 4 != 0) {
            throw new IllegalArgumentException("Float32 payload must contain complete samples");
        }
        float[] samples = new float[payload.remaining() / 4];
        for (int i = 0; i < samples.length; i++) {
            samples[i] = payload.getFloat();
        }
        RoomAudioRingBuffer buffer = rooms.get(session.roomId());
        if (registeredSessions.add(sessionId)) {
            bufferRegistry.register(sessionId, buffer);
        }
        if (!buffer.offer(PcmResampler.toPcm16(samples))) {
            throw new IllegalStateException("AUDIO_QUEUE_FULL");
        }
    }
}
