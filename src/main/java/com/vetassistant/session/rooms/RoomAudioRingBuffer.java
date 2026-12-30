package com.vetassistant.session.rooms;

import com.vetassistant.privacy.RamPurgeable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.TimeUnit;

/** Bounded volatile PCM16 ring buffer with a bounded producer-consumer queue. */
public final class RoomAudioRingBuffer implements RamPurgeable {
    public static final int MAX_CAPACITY_BYTES = 57_600_000;
    public static final int TOTAL_MAX_CAPACITY_BYTES = 3 * MAX_CAPACITY_BYTES;
    public static final int DEFAULT_QUEUE_CAPACITY = 16;

    /** One MiB is reserved for VAD state; the remaining budget is for queued PCM frames. */
    public static final int VAD_STATE_BUDGET_BYTES = 1024 * 1024;

    public static final int MAX_QUEUE_BYTES = 14 * 1024 * 1024;
    public static final int VAD_AND_QUEUE_BUDGET_BYTES = 15 * 1024 * 1024;

    private final int roomId;
    private final byte[] data;
    private final ArrayBlockingQueue<byte[]> queue;
    private int readIndex;
    private int writeIndex;
    private int size;
    private int queuedBytes;
    private boolean purged;

    public RoomAudioRingBuffer(int roomId, int capacityBytes) {
        this(roomId, capacityBytes, DEFAULT_QUEUE_CAPACITY);
    }

    public RoomAudioRingBuffer(int roomId, int capacityBytes, int queueCapacity) {
        RoomContextRegistry.validateRoomId(roomId);
        if (capacityBytes <= 0 || capacityBytes > MAX_CAPACITY_BYTES) {
            throw new IllegalArgumentException("Invalid ring buffer capacity");
        }
        if (queueCapacity <= 0) {
            throw new IllegalArgumentException("queueCapacity must be positive");
        }
        this.roomId = roomId;
        data = new byte[capacityBytes];
        queue = new ArrayBlockingQueue<>(queueCapacity);
    }

    public synchronized boolean offer(byte[] pcm) {
        if (pcm.length == 0 || pcm.length % 2 != 0 || pcm.length > data.length) {
            throw new IllegalArgumentException(
                    "PCM frame must contain complete samples within capacity");
        }
        if (pcm.length > MAX_QUEUE_BYTES
                || queuedBytes > MAX_QUEUE_BYTES - pcm.length
                || !queue.offer(pcm.clone())) {
            return false;
        }
        queuedBytes += pcm.length;
        purged = false;
        write(pcm);
        return true;
    }

    /**
     * Applies backpressure instead of dropping audio or failing the WebSocket immediately. The
     * consumer releases the monitor while draining, so producers can wait for space.
     */
    public synchronized void put(byte[] pcm) throws InterruptedException {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(120);
        while (!offer(pcm)) {
            if (System.nanoTime() >= deadline) {
                throw new IllegalStateException("AUDIO_QUEUE_FULL");
            }
            wait(100);
        }
    }

    private void write(byte[] pcm) {
        int first = Math.min(pcm.length, data.length - writeIndex);
        System.arraycopy(pcm, 0, data, writeIndex, first);
        int remaining = pcm.length - first;
        if (remaining > 0) {
            System.arraycopy(pcm, first, data, 0, remaining);
        }
        writeIndex = (writeIndex + pcm.length) % data.length;
        size = Math.min(data.length, size + pcm.length);
        if (size == data.length) {
            readIndex = writeIndex;
        }
    }

    public synchronized byte[] poll() {
        byte[] frame = queue.poll();
        if (frame != null) {
            queuedBytes -= frame.length;
            notifyAll();
        }
        return frame;
    }

    public synchronized List<byte[]> drain() {
        List<byte[]> drained = new ArrayList<>();
        byte[] frame;
        while ((frame = queue.poll()) != null) {
            queuedBytes -= frame.length;
            drained.add(frame);
        }
        if (!drained.isEmpty()) {
            notifyAll();
        }
        return drained;
    }

    public synchronized void requeue(List<byte[]> frames) {
        if (frames.isEmpty()) {
            return;
        }
        long incomingBytes = 0;
        for (byte[] frame : frames) {
            incomingBytes += frame.length;
        }
        if (frames.size() > queue.remainingCapacity()
                || incomingBytes > MAX_QUEUE_BYTES - queuedBytes) {
            throw new IllegalStateException("PCM requeue exceeds bounded capacity");
        }

        List<byte[]> pending = new ArrayList<>();
        queue.drainTo(pending);
        queuedBytes = 0;
        purged = false;
        for (int i = frames.size() - 1; i >= 0; i--) {
            byte[] frame = frames.get(i);
            queue.offer(frame);
            queuedBytes += frame.length;
        }
        for (byte[] frame : pending) {
            queue.offer(frame);
            queuedBytes += frame.length;
        }
    }

    public synchronized int queuePendingCount() {
        return queue.size();
    }

    public synchronized int queueBytes() {
        return queuedBytes;
    }

    public synchronized int sizeBytes() {
        return size;
    }

    public int roomId() {
        return roomId;
    }

    public int capacityBytes() {
        return data.length;
    }

    public int maxQueueBytes() {
        return MAX_QUEUE_BYTES;
    }

    public synchronized boolean isPurged() {
        return purged;
    }

    @Override
    public synchronized void clear() {
        Arrays.fill(data, (byte) 0);
        readIndex = 0;
        writeIndex = 0;
        size = 0;
        queuedBytes = 0;
        purged = true;
        queue.clear();
        notifyAll();
    }
}
