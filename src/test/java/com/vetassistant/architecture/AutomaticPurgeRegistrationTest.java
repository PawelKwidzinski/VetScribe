package com.vetassistant.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import com.vetassistant.asrorchestration.PerRoomVadPipeline;
import com.vetassistant.privacy.RamPurgeHelper;
import com.vetassistant.session.rooms.RoomAudioRingBufferRegistry;
import com.vetassistant.session.rooms.SessionBufferRegistry;
import com.vetassistant.session.rooms.TranscriptRepository;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class AutomaticPurgeRegistrationTest {
    @Test
    void shouldAutomaticallyPurgeCompatibilityTranscripts() {
        UUID sessionId = UUID.randomUUID();
        SessionBufferRegistry buffers = new SessionBufferRegistry(new RamPurgeHelper());
        TranscriptRepository transcripts = new TranscriptRepository(buffers);
        transcripts.addSegment(sessionId, "volatile transcript");

        buffers.purge(sessionId);

        assertThat(transcripts.getSegments(sessionId)).isEmpty();
    }

    @Test
    void shouldAutomaticallyPurgeRetainedDrainedPcm() {
        UUID sessionId = UUID.randomUUID();
        SessionBufferRegistry buffers = new SessionBufferRegistry(new RamPurgeHelper());
        RoomAudioRingBufferRegistry rooms = new RoomAudioRingBufferRegistry();
        rooms.get(1).offer(new byte[] {1, 0, 2, 0});
        PerRoomVadPipeline pipeline =
                new PerRoomVadPipeline(rooms, (pcm, sampleRate) -> List.of(), buffers);

        pipeline.drain(sessionId, 1);
        buffers.purge(sessionId);
        pipeline.requeue(1);

        assertThat(rooms.get(1).queuePendingCount()).isZero();
    }
}
