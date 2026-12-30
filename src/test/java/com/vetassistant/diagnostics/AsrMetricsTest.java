package com.vetassistant.diagnostics;

import static org.assertj.core.api.Assertions.assertThat;

import com.vetassistant.asrorchestration.AsrConcurrencyLimiter;
import com.vetassistant.asrorchestration.AsrRequest;
import com.vetassistant.asrorchestration.InferenceKind;
import com.vetassistant.asrorchestration.SpeechSegment;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class AsrMetricsTest {
    @Test
    void shouldIsolatePartialCountersFromFinalizedRtfMetrics() {
        AsrConcurrencyLimiter limiter = new AsrConcurrencyLimiter();
        limiter.execute(request(InferenceKind.PARTIAL, 32), () -> "partial");
        var beforeFinal = limiter.snapshot();

        limiter.execute(request(InferenceKind.FINAL, 1_000), () -> sleepBriefly());
        var afterFinal = limiter.snapshot();
        limiter.execute(request(InferenceKind.PARTIAL, 32), () -> "partial-again");

        assertThat(beforeFinal.finalizedInferenceCount()).isZero();
        assertThat(beforeFinal.finalizedRTF()).isZero();
        assertThat(afterFinal.partialInferenceCount()).isEqualTo(1);
        assertThat(afterFinal.finalizedInferenceCount()).isEqualTo(1);
        assertThat(afterFinal.finalizedRTF()).isPositive();
        assertThat(limiter.snapshot().partialInferenceCount()).isEqualTo(2);
        assertThat(limiter.snapshot().finalizedRTF()).isEqualTo(afterFinal.finalizedRTF());
    }

    @Test
    void shouldCountPreemptedPartialRequestsSeparately() {
        AsrConcurrencyLimiter limiter = new AsrConcurrencyLimiter();
        assertThat(limiter.enqueue(request(InferenceKind.PARTIAL, 32))).isTrue();
        assertThat(limiter.enqueue(request(InferenceKind.FINAL, 1_000))).isTrue();

        var snapshot = limiter.snapshot();

        assertThat(snapshot.partialSkippedPreemptedCount()).isEqualTo(1);
        assertThat(snapshot.partialInferenceCount()).isZero();
        assertThat(snapshot.finalizedInferenceCount()).isZero();
    }

    @Test
    void shouldRecordDrainLatencyWithoutChangingInferenceCounters() {
        AsrConcurrencyLimiter limiter = new AsrConcurrencyLimiter();

        limiter.recordDrainLatency(125);
        var snapshot = limiter.snapshot();

        assertThat(snapshot.drainLatencyMs()).isEqualTo(125);
        assertThat(snapshot.finalizedInferenceCount()).isZero();
        assertThat(snapshot.finalizedRTF()).isZero();
    }

    @Test
    void shouldKeepCountersThreadSafe() {
        AsrConcurrencyLimiter limiter = new AsrConcurrencyLimiter(4, 16);

        IntStream.range(0, 20)
                .parallel()
                .forEach(ignored ->
                        limiter.execute(request(InferenceKind.PARTIAL, 32), () -> "partial"));

        assertThat(limiter.snapshot().partialInferenceCount()).isEqualTo(20);
        assertThat(limiter.snapshot().finalizedInferenceCount()).isZero();
    }

    private static AsrRequest request(InferenceKind kind, int durationMs) {
        return new AsrRequest(
                UUID.randomUUID(), 1, new SpeechSegment(new byte[] {1, 0}, 0, durationMs), kind);
    }

    private static String sleepBriefly() {
        try {
            TimeUnit.MILLISECONDS.sleep(20);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(exception);
        }
        return "final";
    }
}
