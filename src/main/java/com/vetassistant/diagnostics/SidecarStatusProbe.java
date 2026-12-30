package com.vetassistant.diagnostics;

/** Supplies current sidecar availability without retaining audio or transcript data. */
@FunctionalInterface
public interface SidecarStatusProbe {
    HealthReport.SidecarStatuses check();
}
