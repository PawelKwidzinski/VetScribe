package com.vetassistant.metrics;

import java.util.List;
import java.util.stream.Collectors;

/** Renders volatile metric chips without losing manual or custom values. */
public final class MetricNoteRenderer {
    private MetricNoteRenderer() {}

    public static String render(List<ClinicalMetric> metrics) {
        return metrics.stream()
                .map(metric ->
                        metric.canonicalName()
                                + ": "
                                + metric.valueText()
                                + (metric.unit().isBlank()
                                                || metric.valueText().endsWith(metric.unit())
                                        ? ""
                                        : " " + metric.unit()))
                .collect(Collectors.joining("\n"));
    }
}
