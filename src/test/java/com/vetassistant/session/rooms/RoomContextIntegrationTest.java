package com.vetassistant.session.rooms;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class RoomContextIntegrationTest {
    @Test
    void shouldKeepThreeRoomAudioTranscriptAndStatusContextsIsolated() {
        // AC-048-1: each room owns distinct volatile audio and transcript context.
        SessionRepository sessions = new SessionRepository();
        RoomAudioRingBufferRegistry audio = new RoomAudioRingBufferRegistry();
        TranscriptRepository transcripts = new TranscriptRepository();
        RoomContextRegistry contexts = new RoomContextRegistry();
        TabLeaseService leases = new TabLeaseService(sessions, contexts);
        RoomStatusService statusService =
                new RoomStatusService(sessions, leases, audio, transcripts);
        for (int roomId = 1; roomId <= 3; roomId++) {
            UUID sessionId = UUID.randomUUID();
            sessions.save(session(roomId, sessionId, RecordingState.RECORDING));
            audio.get(roomId).offer(new byte[] {(byte) roomId, 0});
            transcripts.addSegment(sessionId, "room-" + roomId);
        }

        for (int roomId = 1; roomId <= 3; roomId++) {
            RoomAudioContext audioContext = statusService.audioContext(roomId);
            RoomTranscriptContext transcriptContext = statusService.transcriptContext(roomId);
            assertThat(audioContext.roomId()).isEqualTo(roomId);
            assertThat(audioContext.pendingBytes()).isEqualTo(2);
            assertThat(transcriptContext.roomId()).isEqualTo(roomId);
            assertThat(transcriptContext.segmentCount()).isEqualTo(1);
            assertThat(transcriptContext.sessionId())
                    .isEqualTo(sessions.findActiveByRoomId(roomId).orElseThrow().sessionId());

            RoomStatus status = statusService.status(roomId, null);
            assertThat(status.roomId()).isEqualTo(roomId);
            assertThat(status.route()).isEqualTo("/rooms/" + roomId);
            assertThat(status.occupancy()).isTrue();
            assertThat(status.sessionState()).isEqualTo(RecordingState.RECORDING);
            assertThat(status.activeSessionId()).isEqualTo(transcriptContext.sessionId());
        }

        assertThat(statusService.transcriptContext(1).sessionId())
                .isNotEqualTo(statusService.transcriptContext(2).sessionId());
        assertThat(audio.get(1).poll()).containsExactly(1, 0);
        assertThat(audio.get(2).poll()).containsExactly(2, 0);
        assertThat(audio.get(3).poll()).containsExactly(3, 0);
    }

    @Test
    void shouldBindSessionCreationToTheCurrentLeaseOnly() {
        // AC-050-2: lease binding is optional for legacy creation but exact when supplied.
        SessionRepository sessions = new SessionRepository();
        RoomContextRegistry contexts = new RoomContextRegistry();
        TabLeaseService leases = new TabLeaseService(sessions, contexts);
        SessionService service = new SessionService(sessions, leases, contexts);
        TabLease lease = leases.acquire(1, UUID.randomUUID());

        Session created =
                service.create(new CreateSessionRequest(1, Species.Dog, lease.leaseToken()));
        assertThat(created.leaseToken()).isEqualTo(lease.leaseToken());
        assertThat(contexts.get(1).activeSessionId()).isEqualTo(created.sessionId());
        assertThatThrownBy(() -> service.create(1, Species.Cat, UUID.randomUUID()))
                .isInstanceOf(RoomLockedException.class);
    }

    @Test
    void shouldKeepLatestTerminalSessionWithoutRevivingAnOlderVisit() {
        SessionRepository sessions = new SessionRepository();
        UUID first = UUID.randomUUID();
        UUID second = UUID.randomUUID();
        sessions.save(session(1, first, RecordingState.RECORDING));
        Session latest = session(1, second, RecordingState.RECORDING);
        sessions.save(latest);
        sessions.save(latest.withRecordingCancelled(Instant.now()));
        RoomStatusService statusService =
                new RoomStatusService(
                        sessions,
                        new TabLeaseService(sessions, new RoomContextRegistry()),
                        new RoomAudioRingBufferRegistry(),
                        new TranscriptRepository());

        RoomStatus status = statusService.status(1, null);
        assertThat(status.activeSessionId()).isEqualTo(second);
        assertThat(status.sessionState()).isEqualTo(RecordingState.CANCELLED);
        assertThat(status.occupancy()).isFalse();
    }

    @Test
    void shouldEnforcePcmAndCombinedVadQueueMemoryCeilings() {
        // AC-048-2: exact PCM ceiling and no more than 15 MiB for VAD plus bounded queues.
        assertThat(RoomAudioRingBuffer.MAX_CAPACITY_BYTES).isEqualTo(57_600_000);
        assertThat(RoomAudioRingBuffer.TOTAL_MAX_CAPACITY_BYTES).isEqualTo(172_800_000);
        assertThat(RoomAudioRingBuffer.MAX_QUEUE_BYTES + RoomAudioRingBuffer.VAD_STATE_BUDGET_BYTES)
                .isLessThanOrEqualTo(15 * 1024 * 1024);

        RoomAudioRingBuffer buffer = new RoomAudioRingBuffer(1, 1_024, 2);
        assertThat(buffer.capacityBytes()).isEqualTo(1_024);
        assertThat(buffer.maxQueueBytes()).isEqualTo(RoomAudioRingBuffer.MAX_QUEUE_BYTES);
        buffer.clear();
        assertThat(buffer.isPurged()).isTrue();
    }

    private static Session session(int roomId, UUID sessionId, RecordingState state) {
        return new Session(
                sessionId,
                roomId,
                Species.Dog,
                ConsentState.CONSENT_GRANTED,
                "v1.3",
                Instant.now(),
                false,
                true,
                state,
                null,
                Instant.now(),
                null,
                false);
    }
}
