package com.vetassistant.notegeneration;

import com.vetassistant.dictionary.DiagnosisCodeEntry;
import com.vetassistant.metrics.ClinicalMetric;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/** Volatile approved content retained only for export after source buffers are purged. */
public record ApprovedExportSnapshot(
        UUID sessionId,
        SoapDraft soapDraft,
        List<ClinicalMetric> metrics,
        List<DiagnosisCodeEntry> diagnosisCodes) {
    public ApprovedExportSnapshot {
        Objects.requireNonNull(sessionId, "sessionId");
        Objects.requireNonNull(soapDraft, "soapDraft");
        metrics = List.copyOf(metrics);
        diagnosisCodes = List.copyOf(diagnosisCodes);
    }
}
