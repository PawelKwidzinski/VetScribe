package com.vetassistant.web;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vetassistant.metrics.ClinicalMetric;
import com.vetassistant.metrics.FailSafeMetricService;
import com.vetassistant.metrics.MetricApprovedLockedException;
import com.vetassistant.metrics.MetricSource;
import com.vetassistant.metrics.MetricStatus;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class MetricsControllerTest {
    @Test
    void shouldReturnMetricListAndPersistManualCorrection() throws Exception {
        FailSafeMetricService service = Mockito.mock(FailSafeMetricService.class);
        UUID sessionId = UUID.randomUUID();
        UUID metricId = UUID.randomUUID();
        ClinicalMetric metric = metric(sessionId, metricId);
        when(service.getMetrics(sessionId)).thenReturn(List.of(metric));
        when(service.correctMetric(sessionId, metricId, "39,1")).thenReturn(metric);
        MockMvc mvc = MockMvcBuilders.standaloneSetup(new MetricsController(service)).build();

        mvc.perform(get("/api/sessions/{id}/metrics", sessionId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.metrics[0].canonicalName").value("rectalTemp"));
        mvc.perform(
                        put("/api/sessions/{sessionId}/metrics/{metricId}", sessionId, metricId)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"valueText\":\"39,1\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valueText").value("39,1"));
    }

    @Test
    void shouldRejectApprovedMetricEditAndAcceptCustomParameter() throws Exception {
        FailSafeMetricService service = Mockito.mock(FailSafeMetricService.class);
        UUID sessionId = UUID.randomUUID();
        UUID metricId = UUID.randomUUID();
        when(service.correctMetric(sessionId, metricId, "39,1"))
                .thenThrow(new MetricApprovedLockedException("SOAP_APPROVED_LOCKED"));
        when(service.addCustomMetric(sessionId, "SpO₂", "98%", "%"))
                .thenReturn(customMetric(sessionId, metricId));
        MockMvc mvc = MockMvcBuilders.standaloneSetup(new MetricsController(service)).build();

        mvc.perform(
                        put("/api/sessions/{sessionId}/metrics/{metricId}", sessionId, metricId)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"valueText\":\"39,1\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("SOAP_APPROVED_LOCKED"));
        mvc.perform(
                        post("/api/sessions/{id}/metrics/custom", sessionId)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        "{\"canonicalName\":\"SpO₂\",\"valueText\":\"98%\",\"unit\":\"%\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.custom").value(true))
                .andExpect(jsonPath("$.source").value("CUSTOM"));
    }

    private ClinicalMetric metric(UUID sessionId, UUID metricId) {
        return new ClinicalMetric(
                metricId,
                sessionId,
                "rectalTemp",
                1,
                "39,1",
                new BigDecimal("39.1"),
                "°C",
                MetricStatus.VALID,
                false,
                true,
                "✎",
                MetricSource.MANUAL,
                true,
                false,
                "37,5–39,5 °C");
    }

    private ClinicalMetric customMetric(UUID sessionId, UUID metricId) {
        return new ClinicalMetric(
                metricId,
                sessionId,
                "SpO₂",
                null,
                "98%",
                new BigDecimal("98"),
                "%",
                MetricStatus.VALID,
                false,
                false,
                null,
                MetricSource.CUSTOM,
                false,
                true,
                "custom parameter");
    }
}
