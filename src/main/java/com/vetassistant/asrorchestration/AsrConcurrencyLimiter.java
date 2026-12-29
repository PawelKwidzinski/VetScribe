package com.vetassistant.asrorchestration;

import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.Semaphore;
import java.util.concurrent.atomic.AtomicInteger;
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
            return false;
        }
        if (request.kind() == InferenceKind.FINAL) {
            finalRequests.incrementAndGet();
            queue.removeIf(queued -> queued.kind() == InferenceKind.PARTIAL);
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
            return null;
        }
        permits.acquireUninterruptibly();
        activeCount.incrementAndGet();
        try {
            return inference.get();
        } finally {
            activeCount.decrementAndGet();
            permits.release();
            if (request.kind() == InferenceKind.FINAL) {
                finalRequests.updateAndGet(value -> Math.max(0, value - 1));
            }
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

    public void clear() {
        queue.clear();
        finalRequests.set(0);
    }
}
