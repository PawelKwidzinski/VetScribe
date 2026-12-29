package com.vetassistant.metrics;

/** Raised when a volatile metric chip does not exist. */
public class MetricNotFoundException extends RuntimeException {
    public MetricNotFoundException(String message) {
        super(message);
    }
}
