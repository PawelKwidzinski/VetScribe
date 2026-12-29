package com.vetassistant.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vetassistant.metrics.ClinicalMetric;
import com.vetassistant.metrics.FailSafeMetricService;
import com.vetassistant.metrics.MetricRepository;
import com.vetassistant.metrics.MetricSource;
import com.vetassistant.metrics.MetricStatus;
import com.vetassistant.notegeneration.ApprovedExportSnapshot;
import com.vetassistant.notegeneration.ApprovedExportSnapshotRepository;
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
class ApprovalControlsTemplateTest {
    @Autowired private MockMvc mockMvc;
    @Autowired private SessionRepository sessions;
    @Autowired private SoapDraftRepository drafts;
    @Autowired private MetricRepository metricRepository;
    @Autowired private ApprovedExportSnapshotRepository snapshots;
    @MockitoBean private FailSafeMetricService metricService;

    @Test
    void shouldRenderExplicitApprovalAndDisableExportBeforeApproval() throws Exception {
        UUID sessionId = prepareSession();

        mockMvc.perform(
                        get("/rooms/1/review")
                                .param("sessionId", sessionId.toString())
                                .secure(true))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("id=\"approval-controls\"")))
                .andExpect(content().string(containsString("data-approved=\"false\"")))
                .andExpect(content().string(containsString("id=\"approve-note\"")))
                .andExpect(content().string(containsString("id=\"export-full-note\" disabled")))
                .andExpect(content().string(not(containsString("SOAP_APPROVED_LOCKED"))));
    }

    @Test
    void shouldPreserveApprovedEditsAndEnableExportAfterApproval() throws Exception {
        UUID sessionId = prepareSession();

        mockMvc.perform(
                        post("/api/sessions/{sessionId}/approve", sessionId)
                                .secure(true)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"confirmed\":true}"))
                .andExpect(status().isOk());

        ApprovedExportSnapshot snapshot = snapshots.findBySessionId(sessionId).orElseThrow();
        assertThat(snapshot.soapDraft().sectionS()).isEqualTo("edited S");
        assertThat(snapshot.soapDraft().sectionO()).isEqualTo("edited O");
        assertThat(snapshot.metrics()).hasSize(1);

        mockMvc.perform(
                        get("/rooms/1/review")
                                .param("sessionId", sessionId.toString())
                                .secure(true))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("SOAP_APPROVED_LOCKED")))
                .andExpect(content().string(containsString("edited S")))
                .andExpect(content().string(containsString("edited O")))
                .andExpect(content().string(containsString("98%")))
                .andExpect(content().string(containsString("data-approved=\"true\"")))
                .andExpect(
                        content().string(not(containsString("id=\"export-full-note\" disabled"))))
                .andExpect(content().string(not(containsString("id=\"approve-note\""))));
    }

    private UUID prepareSession() {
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
                        "edited S",
                        "edited O",
                        "edited A",
                        "edited P",
                        false,
                        null,
                        2,
                        Instant.now()));
        ClinicalMetric metric =
                new ClinicalMetric(
                        UUID.randomUUID(),
                        sessionId,
                        "SpO₂",
                        null,
                        "98%",
                        new BigDecimal("98"),
                        "%",
                        MetricStatus.VALID,
                        false,
                        true,
                        "✎",
                        MetricSource.CUSTOM,
                        false,
                        true,
                        "custom parameter");
        metricRepository.save(metric);
        when(metricService.getMetrics(sessionId)).thenReturn(List.of(metric));
        return sessionId;
    }
}
