package com.vetassistant.diagnostics;

import static org.assertj.core.api.Assertions.assertThat;

import com.vetassistant.config.tls.VetAssistantProperties;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class HealthControllerTest {
    @ParameterizedTest
    @ValueSource(strings = {"rtx-hybrid", "solo-vulkan", "rtx-cuda"})
    void shouldReportEverySupportedProfileAsReadyWhenSidecarsAreUp(String profile) {
        HealthController controller =
                new HealthController(
                        properties(profile),
                        () -> new HealthReport.SidecarStatuses("UP", "UP", "UP"));

        HealthReport report = controller.health();

        assertThat(report.profile()).isEqualTo(profile);
        assertThat(report.profileStatus()).isEqualTo("READY");
        assertThat(report.overallStatus()).isEqualTo("UP");
        assertThat(report.deploymentSmokePassed()).isTrue();
    }

    @Test
    void shouldDegradeHealthWhenASidecarIsUnavailable() {
        HealthController controller =
                new HealthController(
                        properties("rtx-hybrid"),
                        () -> new HealthReport.SidecarStatuses("UNAVAILABLE", "UP", "UP"));

        HealthReport report = controller.health();

        assertThat(report.profileStatus()).isEqualTo("DEGRADED");
        assertThat(report.overallStatus()).isEqualTo("DEGRADED");
        assertThat(report.deploymentSmokePassed()).isFalse();
    }

    @Test
    void shouldReportDownWhenNoSidecarIsAvailable() {
        HealthController controller =
                new HealthController(
                        properties("solo-vulkan"),
                        () ->
                                new HealthReport.SidecarStatuses(
                                        "UNAVAILABLE", "DOWN", "UNAVAILABLE"));

        HealthReport report = controller.health();

        assertThat(report.profileStatus()).isEqualTo("UNAVAILABLE");
        assertThat(report.overallStatus()).isEqualTo("DOWN");
        assertThat(report.deploymentSmokePassed()).isFalse();
    }

    private static VetAssistantProperties properties(String profile) {
        VetAssistantProperties properties = new VetAssistantProperties();
        properties.getHardware().setProfile(profile);
        return properties;
    }
}
