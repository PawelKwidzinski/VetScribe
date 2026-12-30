package com.vetassistant.diagnostics;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vetassistant.asrorchestration.AsrConcurrencyLimiter;
import com.vetassistant.asrorchestration.AsrRequest;
import com.vetassistant.asrorchestration.InferenceKind;
import com.vetassistant.asrorchestration.SpeechSegment;
import com.vetassistant.config.tls.VetAssistantProperties;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class DiagnosticsEndpointTest {
    private AsrConcurrencyLimiter limiter;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        limiter = new AsrConcurrencyLimiter();
        limiter.execute(request(InferenceKind.PARTIAL), () -> "partial");
        limiter.execute(request(InferenceKind.FINAL), () -> "final");
        limiter.recordDrainLatency(125);
        VetAssistantProperties properties = new VetAssistantProperties();
        SidecarStatusProbe probe = () -> new HealthReport.SidecarStatuses("UP", "UP", "UP");
        mvc =
                MockMvcBuilders.standaloneSetup(
                                new HealthController(properties, probe),
                                new AsrDiagnosticsController(properties, limiter, probe))
                        .build();
    }

    @Test
    void shouldReturnCompleteHealthReport() throws Exception {
        mvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.profile").value("rtx-hybrid"))
                .andExpect(jsonPath("$.profileStatus").value("READY"))
                .andExpect(jsonPath("$.overallStatus").value("UP"))
                .andExpect(jsonPath("$.sidecars.whisper").value("UP"))
                .andExpect(jsonPath("$.sidecars.sileroVad").value("UP"))
                .andExpect(jsonPath("$.sidecars.llamaBielik").value("UP"))
                .andExpect(jsonPath("$.deploymentSmokePassed").value(true));
    }

    @Test
    void shouldReturnAsrDiagnosticsWithSeparateMetricObjects() throws Exception {
        mvc.perform(get("/api/diagnostics/asr"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.profile").value("rtx-hybrid"))
                .andExpect(jsonPath("$.runtimeStatus").value("UP"))
                .andExpect(jsonPath("$.queueCapacity").value(16))
                .andExpect(jsonPath("$.queuePendingCount").value(0))
                .andExpect(jsonPath("$.partialMetrics.partialInferenceCount").value(1))
                .andExpect(jsonPath("$.partialMetrics.partialSkippedPreemptedCount").value(0))
                .andExpect(jsonPath("$.finalizedMetrics.finalizedInferenceCount").value(1))
                .andExpect(jsonPath("$.finalizedMetrics.finalizedRTF").isNumber())
                .andExpect(jsonPath("$.finalizedMetrics.drainLatencyMs").value(125))
                .andExpect(jsonPath("$.timestamp").isString());
    }

    private static AsrRequest request(InferenceKind kind) {
        return new AsrRequest(
                UUID.randomUUID(), 1, new SpeechSegment(new byte[] {1, 0}, 0, 1_000), kind);
    }
}
