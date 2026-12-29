package com.vetassistant.metrics;

import java.util.List;
import java.util.Objects;

/** OpenAPI-compatible volatile metric chip list. */
public record ClinicalMetricList(List<ClinicalMetric> metrics) {
    public ClinicalMetricList {
        Objects.requireNonNull(metrics, "metrics");
        metrics = List.copyOf(metrics);
    }
}
