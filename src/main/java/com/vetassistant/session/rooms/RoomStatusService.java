package com.vetassistant.session.rooms;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Component;

/** Builds room status from volatile repositories without persisting clinical state. */
@Component
public class RoomStatusService {
    private final SessionRepository sessions;
    private final TabLeaseService leases;
    private final RoomAudioRingBufferRegistry audio;
    private final TranscriptRepository transcripts;

    public RoomStatusService(
            SessionRepository sessions,
            TabLeaseService leases,
            RoomAudioRingBufferRegistry audio,
            TranscriptRepository transcripts) {
        this.sessions = Objects.requireNonNull(sessions, "sessions");
        this.leases = Objects.requireNonNull(leases, "leases");
        this.audio = Objects.requireNonNull(audio, "audio");
        this.transcripts = Objects.requireNonNull(transcripts, "transcripts");
    }

    public RoomStatus status(int roomId, Integer synthesisQueuePosition) {
        RoomContextRegistry.validateRoomId(roomId);
        Optional<Session> active = sessions.findActiveByRoomId(roomId);
        Optional<TabLease> lease = leases.find(roomId);
        UUID sessionLeaseToken = active.map(Session::leaseToken).orElse(null);
        UUID leaseToken = lease.map(TabLease::leaseToken).orElse(sessionLeaseToken);
        boolean locked = lease.map(TabLease::locked).orElse(leaseToken != null);
        boolean banner = lease.map(TabLease::lockBannerVisible).orElse(locked);
        return new RoomStatus(
                roomId,
                "/rooms/" + roomId,
                active.map(sessions::isOccupied).orElse(false),
                active.map(Session::sessionId).orElse(null),
                active.map(Session::recordingState).orElse(null),
                synthesisQueuePosition,
                leaseToken,
                locked,
                banner);
    }

    public RoomAudioContext audioContext(int roomId) {
        RoomContextRegistry.validateRoomId(roomId);
        return audio.find(roomId)
                .map(buffer ->
                        new RoomAudioContext(
                                roomId,
                                buffer.capacityBytes(),
                                buffer.sizeBytes(),
                                buffer.queuePendingCount(),
                                buffer.queueBytes(),
                                buffer.isPurged()))
                .orElseGet(() ->
                        new RoomAudioContext(
                                roomId, RoomAudioRingBuffer.MAX_CAPACITY_BYTES, 0, 0, 0, false));
    }

    public RoomTranscriptContext transcriptContext(int roomId) {
        RoomContextRegistry.validateRoomId(roomId);
        return sessions.findActiveByRoomId(roomId)
                .map(session ->
                        new RoomTranscriptContext(
                                roomId,
                                session.sessionId(),
                                transcripts.getSegments(session.sessionId()).size()))
                .orElseGet(() -> new RoomTranscriptContext(roomId, null, 0));
    }
}
