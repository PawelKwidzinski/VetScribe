package com.vetassistant.asrorchestration;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class AsrConcurrencyLimiterTest {
    @Test
    void shouldDefaultToOneConcurrentRequestAndCapacitySixteen() {
        AsrConcurrencyLimiter limiter = new AsrConcurrencyLimiter();

        assertThat(limiter.maxConcurrentRequests()).isEqualTo(1);
        assertThat(limiter.queueCapacity()).isEqualTo(16);
        for (int i = 0; i < 16; i++) {
            assertThat(limiter.enqueue(request(InferenceKind.PARTIAL))).isTrue();
        }
        assertThat(limiter.enqueue(request(InferenceKind.PARTIAL))).isFalse();
        assertThat(limiter.pendingCount()).isEqualTo(16);
    }

    @Test
    void shouldSkipPartialWhenFinalIsQueuedAndPrioritizeFinal() {
        AsrConcurrencyLimiter limiter = new AsrConcurrencyLimiter();
        assertThat(limiter.enqueue(request(InferenceKind.PARTIAL))).isTrue();

        assertThat(limiter.enqueue(request(InferenceKind.FINAL))).isTrue();
        assertThat(limiter.enqueue(request(InferenceKind.PARTIAL))).isFalse();
        assertThat(limiter.pendingCount()).isEqualTo(1);
        assertThat(limiter.dequeue().orElseThrow().kind()).isEqualTo(InferenceKind.FINAL);
        assertThat(limiter.pendingCount()).isZero();
    }

    @Test
    void shouldReleaseConcurrencyPermitAfterInference() throws Exception {
        AsrConcurrencyLimiter limiter = new AsrConcurrencyLimiter();
        AtomicInteger calls = new AtomicInteger();

        String result =
                limiter.execute(
                        request(InferenceKind.FINAL),
                        () -> {
                            calls.incrementAndGet();
                            return "done";
                        });

        assertThat(result).isEqualTo("done");
        assertThat(calls).hasValue(1);
        assertThat(limiter.activeCount()).isZero();
    }

    private static AsrRequest request(InferenceKind kind) {
        return new AsrRequest(
                UUID.randomUUID(), 1, new SpeechSegment(new byte[] {1, 0}, 0, 32), kind);
    }
}
