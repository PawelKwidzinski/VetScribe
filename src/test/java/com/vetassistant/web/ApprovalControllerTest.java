package com.vetassistant.web;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vetassistant.dictionary.DiagnosisCodeRepository;
import com.vetassistant.metrics.MetricRepository;
import com.vetassistant.notegeneration.ApprovedExportSnapshotRepository;
import com.vetassistant.notegeneration.SoapApprovalService;
import com.vetassistant.notegeneration.SoapDraft;
import com.vetassistant.notegeneration.SoapDraftRepository;
import com.vetassistant.privacy.AuditLogWriter;
import com.vetassistant.privacy.RamPurgeHelper;
import com.vetassistant.session.rooms.ConsentState;
import com.vetassistant.session.rooms.RecordingState;
import com.vetassistant.session.rooms.Session;
import com.vetassistant.session.rooms.SessionBufferRegistry;
import com.vetassistant.session.rooms.SessionRepository;
import com.vetassistant.session.rooms.Species;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class ApprovalControllerTest {
    private SessionRepository sessions;
    private SoapDraftRepository drafts;
    private ApprovedExportSnapshotRepository snapshots;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        sessions = new SessionRepository();
        SessionBufferRegistry buffers = new SessionBufferRegistry(new RamPurgeHelper());
        drafts = new SoapDraftRepository(buffers);
        snapshots = new ApprovedExportSnapshotRepository();
        SoapApprovalService service =
                new SoapApprovalService(
                        sessions,
                        drafts,
                        new MetricRepository(buffers),
                        new DiagnosisCodeRepository(buffers),
                        snapshots,
                        buffers,
                        Mockito.mock(AuditLogWriter.class));
        mvc = MockMvcBuilders.standaloneSetup(new ApprovalController(service)).build();
    }

    @Test
    void shouldRejectApprovalWithoutExplicitConfirmation() throws Exception {
        UUID sessionId = prepareSession(false);

        mvc.perform(
                        post("/api/sessions/{sessionId}/approve", sessionId)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"confirmed\":false}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("APPROVAL_CONFIRMATION_REQUIRED"));
    }

    @Test
    void shouldApproveAndReturnPurgeEvidence() throws Exception {
        UUID sessionId = prepareSession(false);

        mvc.perform(
                        post("/api/sessions/{sessionId}/approve", sessionId)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"confirmed\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sessionId").value(sessionId.toString()))
                .andExpect(jsonPath("$.approved").value(true))
                .andExpect(jsonPath("$.approvedTimestamp").exists())
                .andExpect(jsonPath("$.purgeLatencyMs").value(org.hamcrest.Matchers.lessThan(1000)))
                .andExpect(jsonPath("$.purgeStatus").value("RAM_PURGED_SUCCESS"))
                .andExpect(jsonPath("$.approvedSnapshotReady").value(true));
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
        return sessionId;
    }
}
