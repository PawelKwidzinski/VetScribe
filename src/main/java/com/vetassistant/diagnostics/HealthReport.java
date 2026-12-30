package com.vetassistant.diagnostics;

/** Operational health snapshot for the selected appliance profile. */
public record HealthReport(
        String profile,
        String profileStatus,
        String overallStatus,
        SidecarStatuses sidecars,
        boolean deploymentSmokePassed) {
    public record SidecarStatuses(String whisper, String sileroVad, String llamaBielik) {}
}
