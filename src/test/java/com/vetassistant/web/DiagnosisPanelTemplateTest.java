package com.vetassistant.web;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vetassistant.dictionary.DiagnosisCodeEntry;
import com.vetassistant.dictionary.DiagnosisCodeRepository;
import com.vetassistant.metrics.FailSafeMetricService;
import com.vetassistant.notegeneration.ApprovedExportSnapshot;
import com.vetassistant.notegeneration.ApprovedExportSnapshotRepository;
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
class DiagnosisPanelTemplateTest {
    @Autowired private MockMvc mockMvc;
    @Autowired private SessionRepository sessions;
    @Autowired private SoapDraftRepository drafts;
    @Autowired private DiagnosisCodeRepository diagnosisCodes;
    @Autowired private ApprovedExportSnapshotRepository snapshots;
    @MockitoBean private FailSafeMetricService metricService;

    @Test
    void shouldRenderGroundedCardsAndExactLookupWithoutDeferredAffordances() throws Exception {
        UUID sessionId = prepareSession(false);
        diagnosisCodes.save(diagnosis(sessionId));
        when(metricService.getMetrics(sessionId)).thenReturn(List.of());

        mockMvc.perform(
                        get("/rooms/1/review")
                                .param("sessionId", sessionId.toString())
                                .secure(true))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("id=\"diagnosis-panel\"")))
                .andExpect(content().string(containsString("SRW-STO-001")))
                .andExpect(content().string(containsString("VN-STO-001")))
                .andExpect(content().string(containsString("Choroba przyzębia")))
                .andExpect(content().string(containsString("Morbus periodontalis")))
                .andExpect(content().string(containsString("Pies / Kot")))
                .andExpect(content().string(containsString("id=\"diagnosis-code\"")))
                .andExpect(content().string(containsString("id=\"lookup-diagnosis\"")))
                .andExpect(content().string(not(containsString("suggestion"))))
                .andExpect(content().string(not(containsString("adjudication"))))
                .andExpect(content().string(not(containsString("manual-search"))));
    }

    @Test
    void shouldRenderApprovedCardsAndPreserveThemInExport() throws Exception {
        UUID sessionId = prepareSession(true);
        DiagnosisCodeEntry diagnosis = diagnosis(sessionId);
        snapshots.save(
                new ApprovedExportSnapshot(
                        sessionId, approvedDraft(sessionId), List.of(), List.of(diagnosis)));

        mockMvc.perform(
                        get("/rooms/1/review")
                                .param("sessionId", sessionId.toString())
                                .secure(true))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("SRW-STO-001")))
                .andExpect(content().string(containsString("Choroba przyzębia")));

        mockMvc.perform(get("/api/sessions/{sessionId}/export", sessionId).secure(true))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.html").value(containsString("SRW-STO-001")))
                .andExpect(jsonPath("$.plain").value(containsString("VN-STO-001")))
                .andExpect(jsonPath("$.plain").value(containsString("Choroba przyzębia")));
    }

    private UUID prepareSession(boolean approved) {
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
                        approved ? RecordingState.APPROVED : RecordingState.ENDED,
                        null,
                        Instant.now(),
                        null,
                        approved));
        if (!approved) {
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
        }
        return sessionId;
    }

    private SoapDraft approvedDraft(UUID sessionId) {
        return new SoapDraft(
                UUID.randomUUID(),
                sessionId,
                "S",
                "O",
                "A",
                "P",
                true,
                Instant.now(),
                0,
                Instant.now());
    }

    private DiagnosisCodeEntry diagnosis(UUID sessionId) {
        return new DiagnosisCodeEntry(
                UUID.randomUUID(),
                sessionId,
                "SRW-STO-001",
                "VN-STO-001",
                "Choroba przyzębia",
                "Morbus periodontalis",
                "Pies / Kot",
                true);
    }
}
