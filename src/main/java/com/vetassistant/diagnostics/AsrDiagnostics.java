package com.vetassistant.diagnostics;

import java.time.Instant;

/** Point-in-time ASR runtime and inference metrics. */
public record AsrDiagnostics(
        String profile,
        String runtimeStatus,
        int queueCapacity,
        int queuePendingCount,
        PartialMetrics partialMetrics,
        FinalizedMetrics finalizedMetrics,
        Instant timestamp) {
    public record PartialMetrics(long partialInferenceCount, long partialSkippedPreemptedCount) {}

    public record FinalizedMetrics(
            long finalizedInferenceCount, double finalizedRTF, Long drainLatencyMs) {}
}
