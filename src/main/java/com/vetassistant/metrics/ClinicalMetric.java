package com.vetassistant.metrics;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.UUID;

/** Volatile clinical metric chip with fail-safe verification metadata. */
public record ClinicalMetric(
        UUID metricId,
        UUID sessionId,
        String canonicalName,
        Integer row,
        String valueText,
        BigDecimal numericValue,
        String unit,
        MetricStatus status,
        boolean amberWarning,
        boolean manuallyEdited,
        String editMark,
        MetricSource source,
        boolean isCrucial,
        boolean custom,
        String speciesNormHint) {
    public ClinicalMetric {
        Objects.requireNonNull(metricId, "metricId");
        Objects.requireNonNull(sessionId, "sessionId");
        Objects.requireNonNull(canonicalName, "canonicalName");
        Objects.requireNonNull(valueText, "valueText");
        Objects.requireNonNull(unit, "unit");
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(speciesNormHint, "speciesNormHint");
        if (row != null && row != 1 && row != 2) {
            throw new IllegalArgumentException("row must be 1, 2 or null");
        }
    }
}
