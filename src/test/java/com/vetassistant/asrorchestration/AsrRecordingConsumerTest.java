package com.vetassistant.asrorchestration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.vetassistant.privacy.RamPurgeHelper;
import com.vetassistant.session.rooms.SessionBufferRegistry;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;

class AsrRecordingConsumerTest {
    @Test
    void shouldProcessContinuouslyAndStopCleanly() {
        PerRoomVadPipeline vadPipeline = mock(PerRoomVadPipeline.class);
        IncrementalAsrService asrService = mock(IncrementalAsrService.class);
        AsrRecordingConsumer consumer =
                new AsrRecordingConsumer(
                        vadPipeline, asrService, new SessionBufferRegistry(new RamPurgeHelper()));
        UUID sessionId = UUID.randomUUID();
        when(vadPipeline.drainLive(sessionId, 1)).thenReturn(List.of());

        consumer.start(sessionId, 1);
        verify(vadPipeline, timeout(1_000).atLeastOnce()).drainLive(sessionId, 1);
        consumer.stop(sessionId);

        assertThat(consumer.isRunning(sessionId)).isFalse();
    }

    @Test
    void shouldStopWhenSessionIsPurged() {
        PerRoomVadPipeline vadPipeline = mock(PerRoomVadPipeline.class);
        IncrementalAsrService asrService = mock(IncrementalAsrService.class);
        SessionBufferRegistry buffers = new SessionBufferRegistry(new RamPurgeHelper());
        AsrRecordingConsumer consumer = new AsrRecordingConsumer(vadPipeline, asrService, buffers);
        UUID sessionId = UUID.randomUUID();
        when(vadPipeline.drainLive(sessionId, 1)).thenReturn(List.of());

        consumer.start(sessionId, 1);
        verify(vadPipeline, timeout(1_000).atLeastOnce()).drainLive(sessionId, 1);
        buffers.purge(sessionId);

        assertThat(consumer.isRunning(sessionId)).isFalse();
    }

    @Test
    void shouldKeepDrainingPcmWhileInferenceIsRunning() throws Exception {
        PerRoomVadPipeline vadPipeline = mock(PerRoomVadPipeline.class);
        IncrementalAsrService asrService = mock(IncrementalAsrService.class);
        AsrRecordingConsumer consumer =
                new AsrRecordingConsumer(
                        vadPipeline, asrService, new SessionBufferRegistry(new RamPurgeHelper()));
        UUID sessionId = UUID.randomUUID();
        SpeechSegment segment = new SpeechSegment(new byte[3_200], 0, 200);
        when(vadPipeline.drainLive(sessionId, 1)).thenReturn(List.of(segment), List.of());
        CountDownLatch inferenceStarted = new CountDownLatch(1);
        CountDownLatch releaseInference = new CountDownLatch(1);
        CountDownLatch inferenceFinished = new CountDownLatch(1);
        doAnswer(
                        ignored -> {
                            inferenceStarted.countDown();
                            try {
                                releaseInference.await(2, TimeUnit.SECONDS);
                            } finally {
                                inferenceFinished.countDown();
                            }
                            return List.of();
                        })
                .when(asrService)
                .processSegments(any(), anyInt(), anyList());

        consumer.start(sessionId, 1);
        try {
            assertThat(inferenceStarted.await(1, TimeUnit.SECONDS)).isTrue();
            verify(vadPipeline, timeout(1_000).atLeast(2)).drainLive(sessionId, 1);
        } finally {
            releaseInference.countDown();
            inferenceFinished.await(1, TimeUnit.SECONDS);
            consumer.stop(sessionId);
        }
    }
}
