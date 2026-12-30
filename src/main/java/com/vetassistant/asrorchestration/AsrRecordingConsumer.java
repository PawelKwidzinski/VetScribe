package com.vetassistant.asrorchestration;

import com.vetassistant.session.rooms.SessionBufferRegistry;
import jakarta.annotation.PreDestroy;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Continuously drains each room's PCM queue into finalized VAD/ASR segments. */
public final class AsrRecordingConsumer {
    private static final Logger LOGGER = LoggerFactory.getLogger(AsrRecordingConsumer.class);
    private static final long IDLE_SLEEP_MS = 50;
    private static final int INFERENCE_QUEUE_CAPACITY = 16;
    private static final long INFERENCE_DRAIN_TIMEOUT_SECONDS = 120;

    private final IncrementalAsrService asrService;
    private final PerRoomVadPipeline vadPipeline;
    private final SessionBufferRegistry bufferRegistry;
    private final ConcurrentHashMap<UUID, Task> tasks = new ConcurrentHashMap<>();

    public AsrRecordingConsumer(
            PerRoomVadPipeline vadPipeline,
            IncrementalAsrService asrService,
            SessionBufferRegistry bufferRegistry) {
        this.vadPipeline = vadPipeline;
        this.asrService = asrService;
        this.bufferRegistry = bufferRegistry;
    }

    /** Starts one consumer per session; repeated starts are idempotent. */
    public void start(UUID sessionId, int roomId) {
        Task task = new Task(sessionId, roomId);
        if (tasks.putIfAbsent(sessionId, task) != null) {
            return;
        }
        task.inferenceExecutor = newInferenceExecutor(roomId);
        task.thread =
                Thread.ofVirtual().name("asr-consumer-room-" + roomId).unstarted(() -> run(task));
        bufferRegistry.register(sessionId, () -> stop(sessionId));
        task.thread.start();
    }

    /** Stops consumption and cancels pending inference, for example on cancellation or purge. */
    public void stop(UUID sessionId) {
        Task task = stopConsumer(sessionId);
        if (task != null) {
            task.inferenceExecutor.shutdownNow();
        }
    }

    /** Stops live consumption, drains final PCM, and waits for all queued inference. */
    public void finish(UUID sessionId, int roomId) {
        Task task = stopConsumer(sessionId);
        List<SpeechSegment> segments = vadPipeline.finishLive(sessionId, roomId);
        if (task != null) {
            processAsync(task, segments);
            awaitInference(task);
        } else if (!segments.isEmpty()) {
            asrService.processSegments(sessionId, roomId, segments);
        }
    }

    public boolean isRunning(UUID sessionId) {
        Task task = tasks.get(sessionId);
        return task != null && !task.stopped && task.thread.isAlive();
    }

    @PreDestroy
    public void stopAll() {
        for (UUID sessionId : tasks.keySet()) {
            stop(sessionId);
        }
    }

    private Task stopConsumer(UUID sessionId) {
        Task task = tasks.get(sessionId);
        if (task == null) {
            return null;
        }
        task.stopped = true;
        task.thread.interrupt();
        if (Thread.currentThread() != task.thread) {
            try {
                task.thread.join();
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
            }
        }
        tasks.remove(sessionId, task);
        return task;
    }

    private void run(Task task) {
        try {
            while (!task.stopped) {
                try {
                    List<SpeechSegment> segments =
                            vadPipeline.drainLive(task.sessionId, task.roomId);
                    processAsync(task, segments);
                } catch (RuntimeException exception) {
                    LOGGER.warn(
                            "ASR processing failed for session {}; will retry",
                            task.sessionId,
                            exception);
                }
                try {
                    Thread.sleep(IDLE_SLEEP_MS);
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        } finally {
            tasks.remove(task.sessionId, task);
        }
    }

    private void processAsync(Task task, List<SpeechSegment> segments) {
        if (segments.isEmpty()) {
            return;
        }
        try {
            task.inferenceExecutor.execute(() -> {
                try {
                    asrService.processSegments(task.sessionId, task.roomId, segments);
                } catch (RuntimeException exception) {
                    LOGGER.warn("ASR inference failed for session {}", task.sessionId, exception);
                }
            });
        } catch (RejectedExecutionException exception) {
            if (!task.inferenceExecutor.isShutdown()) {
                asrService.processSegments(task.sessionId, task.roomId, segments);
            } else {
                LOGGER.warn("ASR inference executor is stopped for session {}", task.sessionId);
            }
        }
    }

    private void awaitInference(Task task) {
        task.inferenceExecutor.shutdown();
        try {
            if (!task.inferenceExecutor.awaitTermination(
                    INFERENCE_DRAIN_TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
                task.inferenceExecutor.shutdownNow();
                throw new IllegalStateException("ASR_INFERENCE_DRAIN_TIMEOUT");
            }
        } catch (InterruptedException exception) {
            task.inferenceExecutor.shutdownNow();
            Thread.currentThread().interrupt();
            throw new IllegalStateException("ASR_INFERENCE_INTERRUPTED", exception);
        }
    }

    private static ThreadPoolExecutor newInferenceExecutor(int roomId) {
        return new ThreadPoolExecutor(
                1,
                1,
                0L,
                TimeUnit.MILLISECONDS,
                new ArrayBlockingQueue<>(INFERENCE_QUEUE_CAPACITY),
                Thread.ofVirtual().name("asr-inference-room-" + roomId).factory(),
                new ThreadPoolExecutor.CallerRunsPolicy());
    }

    private static final class Task {
        private final UUID sessionId;
        private final int roomId;
        private volatile boolean stopped;
        private volatile Thread thread;
        private volatile ThreadPoolExecutor inferenceExecutor;

        private Task(UUID sessionId, int roomId) {
            this.sessionId = sessionId;
            this.roomId = roomId;
        }
    }
}
