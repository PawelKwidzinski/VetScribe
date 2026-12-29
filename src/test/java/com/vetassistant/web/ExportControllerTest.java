package com.vetassistant.web;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vetassistant.dictionary.DiagnosisCodeEntry;
import com.vetassistant.notegeneration.ApprovedExportService;
import com.vetassistant.notegeneration.ApprovedExportSnapshot;
import com.vetassistant.notegeneration.ApprovedExportSnapshotRepository;
import com.vetassistant.notegeneration.SoapDraft;
import com.vetassistant.session.rooms.ConsentState;
import com.vetassistant.session.rooms.RecordingState;
import com.vetassistant.session.rooms.Session;
import com.vetassistant.session.rooms.SessionRepository;
import com.vetassistant.session.rooms.Species;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class ExportControllerTest {
    private SessionRepository sessions;
    private ApprovedExportSnapshotRepository snapshots;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        sessions = new SessionRepository();
        snapshots = new ApprovedExportSnapshotRepository();
        mvc =
                MockMvcBuilders.standaloneSetup(
                                new ExportController(
                                        new ApprovedExportService(sessions, snapshots)))
                        .build();
    }

    @Test
    void shouldRejectUnapprovedExport() throws Exception {
        UUID sessionId = prepareSession(false);

        mvc.perform(get("/api/sessions/{sessionId}/export", sessionId))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("EXPORT_NOT_APPROVED"));
    }

    @Test
    void shouldReturnApprovedDualFormatPayloadAndConsumeSnapshot() throws Exception {
        UUID sessionId = prepareSession(true);
        SoapDraft draft =
                new SoapDraft(
                        UUID.randomUUID(),
                        sessionId,
                        "edited S",
                        "edited O",
                        "edited A",
                        "edited P",
                        true,
                        Instant.now(),
                        1,
                        Instant.now());
        DiagnosisCodeEntry diagnosis =
                new DiagnosisCodeEntry(
                        UUID.randomUUID(),
                        sessionId,
                        "A01",
                        "VN01",
                        "Rozpoznanie",
                        "Latin",
                        "Dog",
                        true);
        snapshots.save(new ApprovedExportSnapshot(sessionId, draft, List.of(), List.of(diagnosis)));

        mvc.perform(get("/api/sessions/{sessionId}/export", sessionId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sessionId").value(sessionId.toString()))
                .andExpect(jsonPath("$.approved").value(true))
                .andExpect(
                        jsonPath("$.html").value(org.hamcrest.Matchers.containsString("edited S")))
                .andExpect(jsonPath("$.plain").value(org.hamcrest.Matchers.containsString("VN01")))
                .andExpect(jsonPath("$.sectionPlain.S").value("edited S"))
                .andExpect(jsonPath("$.sectionPlain.O").value("edited O"))
                .andExpect(jsonPath("$.sectionPlain.A").value("edited A"))
                .andExpect(jsonPath("$.sectionPlain.P").value("edited P"));
        org.assertj.core.api.Assertions.assertThat(snapshots.findBySessionId(sessionId)).isEmpty();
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
        return sessionId;
    }
}
