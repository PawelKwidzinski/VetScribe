package com.vetassistant.metrics;

/** Metrics-owned approved lock, avoiding a metrics/note-generation module cycle. */
public class MetricApprovedLockedException extends RuntimeException {
    public MetricApprovedLockedException(String message) {
        super(message);
    }
}
