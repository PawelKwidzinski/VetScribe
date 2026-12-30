package com.vetassistant.diagnostics;

/** Shared status derivation for operational diagnostics. */
final class HealthStatus {
    private HealthStatus() {}

    static String profileStatus(HealthReport.SidecarStatuses sidecars) {
        int available = availableCount(sidecars);
        if (available == 3) {
            return "READY";
        }
        return available == 0 ? "UNAVAILABLE" : "DEGRADED";
    }

    static String overallStatus(HealthReport.SidecarStatuses sidecars) {
        int available = availableCount(sidecars);
        if (available == 3) {
            return "UP";
        }
        return available == 0 ? "DOWN" : "DEGRADED";
    }

    static boolean deploymentSmokePassed(HealthReport.SidecarStatuses sidecars) {
        return availableCount(sidecars) == 3;
    }

    static String asrRuntimeStatus(HealthReport.SidecarStatuses sidecars) {
        int available = (isUp(sidecars.whisper()) ? 1 : 0) + (isUp(sidecars.sileroVad()) ? 1 : 0);
        if (available == 2) {
            return "UP";
        }
        return available == 0 ? "DOWN" : "DEGRADED";
    }

    private static int availableCount(HealthReport.SidecarStatuses sidecars) {
        return (isUp(sidecars.whisper()) ? 1 : 0)
                + (isUp(sidecars.sileroVad()) ? 1 : 0)
                + (isUp(sidecars.llamaBielik()) ? 1 : 0);
    }

    private static boolean isUp(String status) {
        return "UP".equals(status);
    }
}
