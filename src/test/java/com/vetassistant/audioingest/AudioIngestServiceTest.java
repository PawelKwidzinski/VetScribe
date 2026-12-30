package com.vetassistant.audioingest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.vetassistant.session.rooms.ConsentState;
import com.vetassistant.session.rooms.RecordingState;
import com.vetassistant.session.rooms.RoomAudioRingBufferRegistry;
import com.vetassistant.session.rooms.Session;
import com.vetassistant.session.rooms.SessionBufferRegistry;
import com.vetassistant.session.rooms.SessionRepository;
import com.vetassistant.session.rooms.Species;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class AudioIngestServiceTest {
    @Test
    void shouldIngestPcmIntoIsolatedRoomBuffer() {
        // AC-1/AC-2: accepted audio is resampled into the selected room's volatile buffer.
        UUID sessionId = UUID.randomUUID();
        SessionRepository repository = mock(SessionRepository.class);
        Session session =
                new Session(
                        sessionId,
                        2,
                        Species.Dog,
                        ConsentState.CONSENT_GRANTED,
                        "v1.3",
                        null,
                        false,
                        true,
                        RecordingState.RECORDING,
                        null,
                        null,
                        null,
                        false);
        when(repository.findById(sessionId)).thenReturn(Optional.of(session));
        RoomAudioRingBufferRegistry rooms = new RoomAudioRingBufferRegistry();
        AudioIngestService service =
                new AudioIngestService(
                        repository,
                        rooms,
                        new SessionBufferRegistry(new com.vetassistant.privacy.RamPurgeHelper()));
        float[] input = new float[6];
        java.util.Arrays.fill(input, 0.5f);
        ByteBuffer payload = ByteBuffer.allocate(input.length * 4).order(ByteOrder.LITTLE_ENDIAN);
        for (float sample : input) {
            payload.putFloat(sample);
        }
        payload.flip();

        service.ingest(sessionId, payload);

        assertThat(rooms.get(2).queuePendingCount()).isEqualTo(1);
        assertThat(rooms.get(2).sizeBytes()).isEqualTo(4);
    }

    @Test
    void shouldReadLittleEndianFramesFromWebSocket() {
        UUID sessionId = UUID.randomUUID();
        SessionRepository repository = mock(SessionRepository.class);
        Session session =
                new Session(
                        sessionId,
                        2,
                        Species.Dog,
                        ConsentState.CONSENT_GRANTED,
                        "v1.3",
                        null,
                        false,
                        true,
                        RecordingState.RECORDING,
                        null,
                        null,
                        null,
                        false);
        when(repository.findById(sessionId)).thenReturn(Optional.of(session));
        RoomAudioRingBufferRegistry rooms = new RoomAudioRingBufferRegistry();
        AudioIngestService service =
                new AudioIngestService(
                        repository,
                        rooms,
                        new SessionBufferRegistry(new com.vetassistant.privacy.RamPurgeHelper()));
        ByteBuffer payload =
                ByteBuffer.wrap(new byte[] {0, 0, 0, 0x3f, 0, 0, 0, 0x3f, 0, 0, 0, 0x3f});

        service.ingest(sessionId, payload);

        assertThat(rooms.get(2).drain().getFirst()).containsExactly(0, 64);
    }

    @Test
    void shouldRefuseIngestionWithoutConsent() {
        UUID sessionId = UUID.randomUUID();
        SessionRepository repository = mock(SessionRepository.class);
        Session session =
                new Session(
                        sessionId,
                        1,
                        Species.Dog,
                        ConsentState.AWAITING_CONSENT,
                        null,
                        null,
                        false,
                        null,
                        RecordingState.ENDED,
                        null,
                        null,
                        null,
                        false);
        when(repository.findById(sessionId)).thenReturn(Optional.of(session));
        AudioIngestService service =
                new AudioIngestService(
                        repository,
                        new RoomAudioRingBufferRegistry(),
                        new SessionBufferRegistry(new com.vetassistant.privacy.RamPurgeHelper()));

        assertThatThrownBy(() -> service.ingest(sessionId, ByteBuffer.allocate(12)))
                .isInstanceOf(com.vetassistant.session.rooms.ConsentRequiredException.class);
    }
}
