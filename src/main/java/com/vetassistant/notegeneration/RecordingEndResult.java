package com.vetassistant.notegeneration;

import com.vetassistant.metrics.ClinicalMetric;
import com.vetassistant.session.rooms.RecordingState;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/** Recording-end result with drain, synthesis and volatile draft evidence. */
public record RecordingEndResult(
        UUID sessionId,
        RecordingState recordingState,
        long drainLatencyMs,
        long timeToSoapMs,
        SoapDraft soapDraft,
        List<ClinicalMetric> metrics) {
    public RecordingEndResult {
        Objects.requireNonNull(sessionId, "sessionId");
        Objects.requireNonNull(recordingState, "recordingState");
        Objects.requireNonNull(soapDraft, "soapDraft");
        Objects.requireNonNull(metrics, "metrics");
        if (drainLatencyMs < 0 || timeToSoapMs < 0) {
            throw new IllegalArgumentException("Latency values must not be negative");
        }
        metrics = List.copyOf(metrics);
    }
}
