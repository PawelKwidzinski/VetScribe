package com.vetassistant.asrorchestration;

import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.Semaphore;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Supplier;

/** Bounded ASR queue with final-inference priority and a concurrency ceiling. */
public final class AsrConcurrencyLimiter {
    public static final int DEFAULT_MAX_CONCURRENT_REQUESTS = 1;
    public static final int DEFAULT_QUEUE_CAPACITY = 16;

    private final int maxConcurrentRequests;
    private final int queueCapacity;
    private final ArrayBlockingQueue<AsrRequest> queue;
    private final Semaphore permits;
    private final AtomicInteger activeCount = new AtomicInteger();
    private final AtomicInteger finalRequests = new AtomicInteger();
    private final AtomicLong partialInferenceCount = new AtomicLong();
    private final AtomicLong partialSkippedPreemptedCount = new AtomicLong();
    private final AtomicLong finalizedInferenceCount = new AtomicLong();
    private final AtomicLong finalizedInferenceNanos = new AtomicLong();
    private final AtomicLong finalizedAudioMs = new AtomicLong();
    private final AtomicLong drainLatencyMs = new AtomicLong(-1);

    public AsrConcurrencyLimiter() {
        this(DEFAULT_MAX_CONCURRENT_REQUESTS, DEFAULT_QUEUE_CAPACITY);
    }

    public AsrConcurrencyLimiter(int maxConcurrentRequests, int queueCapacity) {
        if (maxConcurrentRequests <= 0 || queueCapacity <= 0) {
            throw new IllegalArgumentException("ASR limits must be positive");
        }
        this.maxConcurrentRequests = maxConcurrentRequests;
        this.queueCapacity = queueCapacity;
        this.queue = new ArrayBlockingQueue<>(queueCapacity);
        this.permits = new Semaphore(maxConcurrentRequests);
    }

    public boolean enqueue(AsrRequest request) {
        Objects.requireNonNull(request, "request");
        if (request.kind() == InferenceKind.PARTIAL && finalRequests.get() > 0) {
            partialSkippedPreemptedCount.incrementAndGet();
            return false;
        }
        if (request.kind() == InferenceKind.FINAL) {
            finalRequests.incrementAndGet();
            AtomicInteger preempted = new AtomicInteger();
            queue.removeIf(queued -> {
                if (queued.kind() == InferenceKind.PARTIAL) {
                    preempted.incrementAndGet();
                    return true;
                }
                return false;
            });
            partialSkippedPreemptedCount.addAndGet(preempted.get());
        }
        if (!queue.offer(request)) {
            if (request.kind() == InferenceKind.FINAL) {
                finalRequests.updateAndGet(value -> Math.max(0, value - 1));
            }
            return false;
        }
        return true;
    }

    public Optional<AsrRequest> dequeue() {
        return Optional.ofNullable(queue.poll());
    }

    public <T> T execute(AsrRequest request, Supplier<T> inference) {
        Objects.requireNonNull(request, "request");
        Objects.requireNonNull(inference, "inference");
        if (request.kind() == InferenceKind.PARTIAL && finalRequests.get() > 0) {
            partialSkippedPreemptedCount.incrementAndGet();
            return null;
        }
        permits.acquireUninterruptibly();
        activeCount.incrementAndGet();
        long inferenceStarted = System.nanoTime();
        if (request.kind() == InferenceKind.PARTIAL) {
            partialInferenceCount.incrementAndGet();
        } else {
            finalizedInferenceCount.incrementAndGet();
        }
        try {
            return inference.get();
        } finally {
            long inferenceNanos = System.nanoTime() - inferenceStarted;
            if (request.kind() == InferenceKind.FINAL) {
                finalizedInferenceNanos.addAndGet(inferenceNanos);
                finalizedAudioMs.addAndGet(Math.max(1, request.segment().durationMs()));
                finalRequests.updateAndGet(value -> Math.max(0, value - 1));
            }
            activeCount.decrementAndGet();
            permits.release();
        }
    }

    public int maxConcurrentRequests() {
        return maxConcurrentRequests;
    }

    public int queueCapacity() {
        return queueCapacity;
    }

    public int pendingCount() {
        return queue.size();
    }

    public int activeCount() {
        return activeCount.get();
    }

    /** Records the wall-clock time spent draining a room's finalized ASR work. */
    public void recordDrainLatency(long latencyMs) {
        if (latencyMs < 0) {
            throw new IllegalArgumentException("Drain latency must not be negative");
        }
        drainLatencyMs.set(latencyMs);
    }

    /** Returns a snapshot of the atomic metric values for diagnostics. */
    public MetricsSnapshot snapshot() {
        long audioMs = finalizedAudioMs.get();
        double finalizedRTF =
                audioMs == 0
                        ? 0.0
                        : (finalizedInferenceNanos.get() / 1_000_000_000.0) / (audioMs / 1_000.0);
        long drainLatency = drainLatencyMs.get();
        return new MetricsSnapshot(
                partialInferenceCount.get(),
                partialSkippedPreemptedCount.get(),
                finalizedInferenceCount.get(),
                finalizedRTF,
                drainLatency < 0 ? null : drainLatency);
    }

    public void clear() {
        queue.clear();
        finalRequests.set(0);
    }

    /** Atomic snapshot; partial counters never contribute to finalized RTF. */
    public record MetricsSnapshot(
            long partialInferenceCount,
            long partialSkippedPreemptedCount,
            long finalizedInferenceCount,
            double finalizedRTF,
            Long drainLatencyMs) {}
}
