package com.vetassistant.diagnostics;

import com.vetassistant.config.tls.HardwareProfile;
import com.vetassistant.config.tls.VetAssistantProperties;
import java.util.Objects;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Exposes operational health without exposing clinical or audio payloads. */
@RestController
public class HealthController {
    private final VetAssistantProperties properties;
    private final SidecarStatusProbe sidecarStatusProbe;

    public HealthController(
            VetAssistantProperties properties, SidecarStatusProbe sidecarStatusProbe) {
        this.properties = Objects.requireNonNull(properties, "properties");
        this.sidecarStatusProbe = Objects.requireNonNull(sidecarStatusProbe, "sidecarStatusProbe");
    }

    @GetMapping("/api/health")
    public HealthReport health() {
        String profile = HardwareProfile.fromId(properties.getHardware().getProfile()).getId();
        HealthReport.SidecarStatuses sidecars = sidecarStatusProbe.check();
        return new HealthReport(
                profile,
                HealthStatus.profileStatus(sidecars),
                HealthStatus.overallStatus(sidecars),
                sidecars,
                HealthStatus.deploymentSmokePassed(sidecars));
    }
}
