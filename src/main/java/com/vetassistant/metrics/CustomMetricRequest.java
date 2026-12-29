package com.vetassistant.metrics;

/** Vet-added custom clinical parameter payload. */
public record CustomMetricRequest(String canonicalName, String valueText, String unit) {}
