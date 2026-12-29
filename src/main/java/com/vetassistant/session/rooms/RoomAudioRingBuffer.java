package com.vetassistant.session.rooms;

import com.vetassistant.privacy.RamPurgeable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;

/** Bounded volatile PCM16 ring buffer with a bounded producer-consumer queue. */
public final class RoomAudioRingBuffer implements RamPurgeable {
    public static final int MAX_CAPACITY_BYTES = 57_600_000;
    public static final int DEFAULT_QUEUE_CAPACITY = 16;

    private final byte[] data;
    private final ArrayBlockingQueue<byte[]> queue;
    private int readIndex;
    private int writeIndex;
    private int size;

    public RoomAudioRingBuffer(int roomId, int capacityBytes) {
        this(roomId, capacityBytes, DEFAULT_QUEUE_CAPACITY);
    }

    public RoomAudioRingBuffer(int roomId, int capacityBytes, int queueCapacity) {
        if (roomId < 1 || roomId > 3) {
            throw new IllegalArgumentException("roomId must be between 1 and 3");
        }
        if (capacityBytes <= 0 || capacityBytes > MAX_CAPACITY_BYTES) {
            throw new IllegalArgumentException("Invalid ring buffer capacity");
        }
        if (queueCapacity <= 0) {
            throw new IllegalArgumentException("queueCapacity must be positive");
        }
        data = new byte[capacityBytes];
        queue = new ArrayBlockingQueue<>(queueCapacity);
    }

    public synchronized boolean offer(byte[] pcm) {
        if (pcm.length == 0 || pcm.length % 2 != 0 || pcm.length > data.length) {
            throw new IllegalArgumentException(
                    "PCM frame must contain complete samples within capacity");
        }
        if (!queue.offer(pcm.clone())) {
            return false;
        }
        write(pcm);
        return true;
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
        return queue.poll();
    }

    public synchronized List<byte[]> drain() {
        List<byte[]> drained = new ArrayList<>();
        byte[] frame;
        while ((frame = queue.poll()) != null) {
            drained.add(frame);
        }
        return drained;
    }

    public synchronized void requeue(List<byte[]> frames) {
        if (frames.isEmpty()) {
            return;
        }
        List<byte[]> pending = new ArrayList<>();
        queue.drainTo(pending);
        for (int i = frames.size() - 1; i >= 0; i--) {
            if (!queue.offer(frames.get(i))) {
                throw new IllegalStateException("PCM requeue exceeds bounded capacity");
            }
        }
        for (byte[] frame : pending) {
            if (!queue.offer(frame)) {
                throw new IllegalStateException("PCM requeue exceeds bounded capacity");
            }
        }
    }

    public synchronized int queuePendingCount() {
        return queue.size();
    }

    public synchronized int sizeBytes() {
        return size;
    }

    @Override
    public synchronized void clear() {
        Arrays.fill(data, (byte) 0);
        readIndex = 0;
        writeIndex = 0;
        size = 0;
        queue.clear();
    }
}
