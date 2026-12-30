package com.vetassistant.diagnostics;

import com.vetassistant.asrorchestration.AsrConcurrencyLimiter;
import com.vetassistant.config.tls.HardwareProfile;
import com.vetassistant.config.tls.VetAssistantProperties;
import java.time.Instant;
import java.util.Objects;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Exposes ASR queue and inference diagnostics for SLA/RTF validation. */
@RestController
public class AsrDiagnosticsController {
    private final VetAssistantProperties properties;
    private final AsrConcurrencyLimiter limiter;
    private final SidecarStatusProbe sidecarStatusProbe;

    public AsrDiagnosticsController(
            VetAssistantProperties properties,
            AsrConcurrencyLimiter limiter,
            SidecarStatusProbe sidecarStatusProbe) {
        this.properties = Objects.requireNonNull(properties, "properties");
        this.limiter = Objects.requireNonNull(limiter, "limiter");
        this.sidecarStatusProbe = Objects.requireNonNull(sidecarStatusProbe, "sidecarStatusProbe");
    }

    @GetMapping("/api/diagnostics/asr")
    public AsrDiagnostics diagnostics() {
        String profile = HardwareProfile.fromId(properties.getHardware().getProfile()).getId();
        AsrConcurrencyLimiter.MetricsSnapshot metrics = limiter.snapshot();
        HealthReport.SidecarStatuses sidecars = sidecarStatusProbe.check();
        return new AsrDiagnostics(
                profile,
                HealthStatus.asrRuntimeStatus(sidecars),
                limiter.queueCapacity(),
                limiter.pendingCount(),
                new AsrDiagnostics.PartialMetrics(
                        metrics.partialInferenceCount(), metrics.partialSkippedPreemptedCount()),
                new AsrDiagnostics.FinalizedMetrics(
                        metrics.finalizedInferenceCount(),
                        metrics.finalizedRTF(),
                        metrics.drainLatencyMs()),
                Instant.now());
    }
}
