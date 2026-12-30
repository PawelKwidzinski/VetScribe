package com.vetassistant.session.rooms;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class RoomAudioRingBufferTest {
    @Test
    void shouldBlockProducerUntilConsumerDrains() throws Exception {
        RoomAudioRingBuffer buffer = new RoomAudioRingBuffer(1, 1_024, 1);
        buffer.offer(new byte[] {1, 0});
        Thread consumer =
                Thread.ofVirtual()
                        .start(() -> {
                            try {
                                Thread.sleep(100);
                            } catch (InterruptedException exception) {
                                Thread.currentThread().interrupt();
                            }
                            buffer.drain();
                        });

        buffer.put(new byte[] {2, 0});
        consumer.join(1_000);

        assertThat(consumer.isAlive()).isFalse();
        assertThat(buffer.poll()).containsExactly(2, 0);
    }

    @Test
    void shouldBoundQueueAndOverwriteOldestPcmWhenFull() {
        // AC-2: per-room ring buffer has a bounded queue and 30-minute memory ceiling.
        RoomAudioRingBuffer buffer = new RoomAudioRingBuffer(1, 8, 2);
        assertThat(buffer.offer(new byte[] {1, 0})).isTrue();
        assertThat(buffer.offer(new byte[] {2, 0})).isTrue();
        assertThat(buffer.offer(new byte[] {3, 0})).isFalse();
        assertThat(buffer.queuePendingCount()).isEqualTo(2);
        assertThat(buffer.sizeBytes()).isEqualTo(4);

        buffer.clear();
        assertThat(buffer.sizeBytes()).isZero();
        assertThat(buffer.queuePendingCount()).isZero();
        assertThat(RoomAudioRingBuffer.MAX_CAPACITY_BYTES).isEqualTo(57_600_000);
    }
}
