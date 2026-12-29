package com.vetassistant.web;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vetassistant.metrics.ClinicalMetric;
import com.vetassistant.metrics.FailSafeMetricService;
import com.vetassistant.metrics.MetricSource;
import com.vetassistant.metrics.MetricStatus;
import com.vetassistant.notegeneration.SoapDraft;
import com.vetassistant.notegeneration.SoapDraftRepository;
import com.vetassistant.session.rooms.ConsentState;
import com.vetassistant.session.rooms.RecordingState;
import com.vetassistant.session.rooms.Session;
import com.vetassistant.session.rooms.SessionRepository;
import com.vetassistant.session.rooms.Species;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class ReviewTemplateIntegrationTest {
    @Autowired private MockMvc mockMvc;
    @Autowired private SessionRepository sessions;
    @Autowired private SoapDraftRepository drafts;
    @MockitoBean private FailSafeMetricService metrics;

    @Test
    void shouldRenderReviewTemplateWithMetricRecords() throws Exception {
        UUID sessionId = UUID.randomUUID();
        sessions.save(
                new Session(
                        sessionId,
                        1,
                        Species.Dog,
                        ConsentState.CONSENT_GRANTED,
                        "v1.3",
                        Instant.now(),
                        false,
                        true,
                        RecordingState.ENDED,
                        null,
                        Instant.now(),
                        null,
                        false));
        drafts.save(
                new SoapDraft(
                        UUID.randomUUID(),
                        sessionId,
                        "S",
                        "O",
                        "A",
                        "P",
                        false,
                        null,
                        0,
                        Instant.now()));
        ClinicalMetric metric =
                new ClinicalMetric(
                        UUID.randomUUID(),
                        sessionId,
                        "rectalTemp",
                        1,
                        "38,6",
                        null,
                        "°C",
                        MetricStatus.VALID,
                        false,
                        true,
                        "✎",
                        MetricSource.MANUAL,
                        true,
                        false,
                        "37,5–39,5 °C");
        when(metrics.getMetrics(sessionId)).thenReturn(List.of(metric));

        mockMvc.perform(
                        get("/rooms/1/review")
                                .param("sessionId", sessionId.toString())
                                .secure(true))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Row 1")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Row 2")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("38,6")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("37,5–39,5 °C")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("data-metric-id")))
                .andExpect(
                        content().string(org.hamcrest.Matchers.containsString("VetMetrics.save")));
    }
}
