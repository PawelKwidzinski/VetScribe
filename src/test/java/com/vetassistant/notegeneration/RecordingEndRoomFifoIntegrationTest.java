package com.vetassistant.notegeneration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.when;

import com.vetassistant.asrorchestration.AsrTranscriptStore;
import com.vetassistant.asrorchestration.IncrementalAsrService;
import com.vetassistant.config.tls.HardwareProfile;
import com.vetassistant.privacy.AuditLogWriter;
import com.vetassistant.session.rooms.ConsentState;
import com.vetassistant.session.rooms.RecordingState;
import com.vetassistant.session.rooms.Session;
import com.vetassistant.session.rooms.SessionRepository;
import com.vetassistant.session.rooms.Species;
import com.vetassistant.session.rooms.WebSocketSessionRegistry;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class RecordingEndRoomFifoIntegrationTest {
    @Test
    void shouldCoordinateThreeRecordingEndCallsThroughExistingOrchestrator() throws Exception {
        // AC-049-1/2: deterministic fake sidecar, real recording-end orchestration and FIFO slots.
        SessionRepository sessions = new SessionRepository();
        AsrTranscriptStore transcripts = new AsrTranscriptStore();
        for (int roomId = 1; roomId <= 3; roomId++) {
            UUID sessionId = UUID.randomUUID();
            sessions.save(session(roomId, sessionId));
            transcripts.add(sessionId, roomId, 0, 100, "Puls 14,2 room-" + roomId);
        }
        IncrementalAsrService asr = Mockito.mock(IncrementalAsrService.class);
        when(asr.processRoom(any(), anyInt())).thenReturn(List.of());
        SynthesisCoordinator coordinator =
                new SynthesisCoordinator(HardwareProfile.RTX_CUDA, new SoloVulkanSwapGate());
        CountDownLatch firstStarted = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        List<Integer> order = new CopyOnWriteArrayList<>();
        LlamaSidecar sidecar =
                prompt -> {
                    int roomId = prompt.contains("room-1") ? 1 : prompt.contains("room-2") ? 2 : 3;
                    order.add(roomId);
                    if (roomId == 1) {
                        firstStarted.countDown();
                        await(release);
                    }
                    return "{\"S\":\"\",\"O\":\"Puls 14,2\",\"A\":\"\",\"P\":\"\"}";
                };
        SoapDraftRepository drafts = new SoapDraftRepository();
        SoapSynthesisService synthesis =
                new SoapSynthesisService(sessions, transcripts, drafts, sidecar, coordinator);
        RecordingEndOrchestrator orchestrator =
                new RecordingEndOrchestrator(
                        sessions,
                        asr,
                        synthesis,
                        transcripts,
                        drafts,
                        new WebSocketSessionRegistry(),
                        Mockito.mock(AuditLogWriter.class));
        ExecutorService executor = Executors.newFixedThreadPool(3);
        try {
            Future<RecordingEndResult> first = end(orchestrator, sessions, 1, executor);
            assertThat(firstStarted.await(2, TimeUnit.SECONDS)).isTrue();
            Future<RecordingEndResult> second = end(orchestrator, sessions, 2, executor);
            awaitUntil(() -> coordinator.queuePosition(2) != null);
            Future<RecordingEndResult> third = end(orchestrator, sessions, 3, executor);
            awaitUntil(() -> coordinator.queuePosition(3) != null);

            assertThat(coordinator.parallelSlots()).isEqualTo(1);
            assertThat(coordinator.queuePosition(1)).isEqualTo(1);
            assertThat(coordinator.queuePosition(2)).isEqualTo(2);
            assertThat(coordinator.queuePosition(3)).isEqualTo(3);
            release.countDown();
            first.get(2, TimeUnit.SECONDS);
            second.get(2, TimeUnit.SECONDS);
            third.get(2, TimeUnit.SECONDS);
            assertThat(order).containsExactly(1, 2, 3);
            assertThat(coordinator.activeSynthesisCount()).isZero();
        } finally {
            release.countDown();
            executor.shutdownNow();
        }
    }

    private static Future<RecordingEndResult> end(
            RecordingEndOrchestrator orchestrator,
            SessionRepository sessions,
            int roomId,
            ExecutorService executor) {
        UUID sessionId = sessions.findActiveByRoomId(roomId).orElseThrow().sessionId();
        return executor.submit(() -> orchestrator.endRecording(sessionId));
    }

    private static Session session(int roomId, UUID sessionId) {
        return new Session(
                sessionId,
                roomId,
                Species.Dog,
                ConsentState.CONSENT_GRANTED,
                "v1.3",
                Instant.now(),
                false,
                true,
                RecordingState.RECORDING,
                null,
                Instant.now(),
                null,
                false);
    }

    private static void await(CountDownLatch latch) {
        try {
            latch.await();
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(exception);
        }
    }

    private static void awaitUntil(BooleanSupplier condition) throws InterruptedException {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(2);
        while (!condition.getAsBoolean()) {
            if (System.nanoTime() > deadline) {
                throw new AssertionError("Condition was not met within two seconds");
            }
            Thread.sleep(5);
        }
    }
}
