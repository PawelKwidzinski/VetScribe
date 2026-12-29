package com.vetassistant.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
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
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class ReviewEditingTemplateTest {
    @Autowired private MockMvc mockMvc;
    @Autowired private SessionRepository sessions;
    @Autowired private SoapDraftRepository drafts;
    @MockitoBean private FailSafeMetricService metrics;

    @Test
    void shouldRenderEditingControlsAndPersistEdits() throws Exception {
        UUID sessionId = prepareSession(false);

        mockMvc.perform(
                        get("/rooms/1/review")
                                .param("sessionId", sessionId.toString())
                                .secure(true))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("name=\"sectionS\"")))
                .andExpect(content().string(containsString("name=\"sectionO\"")))
                .andExpect(content().string(containsString("name=\"sectionA\"")))
                .andExpect(content().string(containsString("name=\"sectionP\"")))
                .andExpect(content().string(containsString("type=\"submit\"")))
                .andExpect(content().string(containsString("hx-put")));

        mockMvc.perform(
                        put("/api/sessions/{sessionId}/soap", sessionId)
                                .secure(true)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"sectionS\":\"edited S\",\"sectionO\":\"edited O\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(
                        get("/rooms/1/review")
                                .param("sessionId", sessionId.toString())
                                .secure(true))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("edited S")))
                .andExpect(content().string(containsString("edited O")));
        assertThat(drafts.findBySessionId(sessionId).orElseThrow().sectionS())
                .isEqualTo("edited S");
        assertThat(drafts.findBySessionId(sessionId).orElseThrow().sectionO())
                .isEqualTo("edited O");
    }

    @Test
    void shouldRenderApprovedLockAndCustomChip() throws Exception {
        UUID sessionId = UUID.randomUUID();
        prepareSession(sessionId, true, customMetric(sessionId));

        mockMvc.perform(
                        get("/rooms/1/review")
                                .param("sessionId", sessionId.toString())
                                .secure(true))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("SOAP_APPROVED_LOCKED")))
                .andExpect(content().string(containsString("SpO₂")))
                .andExpect(content().string(containsString("98%")))
                .andExpect(content().string(containsString("data-custom=\"true\"")))
                .andExpect(content().string(containsString("disabled")));
    }

    private UUID prepareSession(boolean approved, ClinicalMetric... metricList) {
        UUID sessionId = UUID.randomUUID();
        prepareSession(sessionId, approved, metricList);
        return sessionId;
    }

    private void prepareSession(UUID sessionId, boolean approved, ClinicalMetric... metricList) {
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
                        approved ? RecordingState.APPROVED : RecordingState.ENDED,
                        null,
                        Instant.now(),
                        null,
                        approved));
        drafts.save(
                new SoapDraft(
                        UUID.randomUUID(),
                        sessionId,
                        "S",
                        "O",
                        "A",
                        "P",
                        approved,
                        approved ? Instant.now() : null,
                        0,
                        Instant.now()));
        when(metrics.getMetrics(sessionId)).thenReturn(List.of(metricList));
    }

    private ClinicalMetric customMetric(UUID sessionId) {
        return new ClinicalMetric(
                UUID.randomUUID(),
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
