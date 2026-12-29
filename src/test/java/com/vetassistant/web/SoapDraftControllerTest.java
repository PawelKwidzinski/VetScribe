package com.vetassistant.web;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vetassistant.notegeneration.SoapDraft;
import com.vetassistant.notegeneration.SoapDraftRepository;
import com.vetassistant.notegeneration.SoapDraftService;
import com.vetassistant.session.rooms.ConsentState;
import com.vetassistant.session.rooms.RecordingState;
import com.vetassistant.session.rooms.Session;
import com.vetassistant.session.rooms.SessionRepository;
import com.vetassistant.session.rooms.Species;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class SoapDraftControllerTest {
    private SessionRepository sessions;
    private SoapDraftRepository drafts;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        sessions = new SessionRepository();
        drafts = new SoapDraftRepository();
        mvc =
                MockMvcBuilders.standaloneSetup(
                                new SoapDraftController(new SoapDraftService(sessions, drafts)))
                        .build();
    }

    @Test
    void shouldReturnSoapDraft() throws Exception {
        UUID sessionId = UUID.randomUUID();
        sessions.save(session(sessionId, false));
        drafts.save(draft(sessionId, "S", "O", "A", "P", 0));

        mvc.perform(get("/api/sessions/{sessionId}/soap", sessionId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sessionId").value(sessionId.toString()))
                .andExpect(jsonPath("$.sectionS").value("S"))
                .andExpect(jsonPath("$.sectionO").value("O"))
                .andExpect(jsonPath("$.sectionA").value("A"))
                .andExpect(jsonPath("$.sectionP").value("P"))
                .andExpect(jsonPath("$.revisionCount").value(0));
    }

    @Test
    void shouldApplyClinicianEdits() throws Exception {
        UUID sessionId = UUID.randomUUID();
        sessions.save(session(sessionId, false));
        drafts.save(draft(sessionId, "S", "O", "A", "P", 0));

        mvc.perform(
                        put("/api/sessions/{sessionId}/soap", sessionId)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"sectionS\":\"edited S\",\"sectionO\":\"edited O\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sectionS").value("edited S"))
                .andExpect(jsonPath("$.sectionO").value("edited O"))
                .andExpect(jsonPath("$.sectionA").value("A"))
                .andExpect(jsonPath("$.sectionP").value("P"))
                .andExpect(jsonPath("$.revisionCount").value(1))
                .andExpect(jsonPath("$.lastModifiedAt").exists());

        mvc.perform(get("/api/sessions/{sessionId}/soap", sessionId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sectionS").value("edited S"))
                .andExpect(jsonPath("$.sectionO").value("edited O"));
    }

    @Test
    void shouldRejectApprovedEdit() throws Exception {
        UUID sessionId = UUID.randomUUID();
        sessions.save(session(sessionId, true));
        drafts.save(draft(sessionId, "S", "O", "A", "P", 0));

        mvc.perform(
                        put("/api/sessions/{sessionId}/soap", sessionId)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"sectionS\":\"edit\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("SOAP_APPROVED_LOCKED"));
    }

    @Test
    void shouldRejectEmptyEdit() throws Exception {
        UUID sessionId = UUID.randomUUID();
        sessions.save(session(sessionId, false));
        drafts.save(draft(sessionId, "S", "O", "A", "P", 0));

        mvc.perform(
                        put("/api/sessions/{sessionId}/soap", sessionId)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("SOAP_EDIT_INVALID"));
    }

    @Test
    void shouldReturnNotFoundForMissingDraft() throws Exception {
        UUID sessionId = UUID.randomUUID();
        sessions.save(session(sessionId, false));

        mvc.perform(get("/api/sessions/{sessionId}/soap", sessionId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("SOAP_DRAFT_NOT_FOUND"));
    }

    private Session session(UUID id, boolean approved) {
        return new Session(
                id,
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
                approved);
    }

    private SoapDraft draft(UUID sessionId, String s, String o, String a, String p, int revision) {
        return new SoapDraft(
                UUID.randomUUID(), sessionId, s, o, a, p, false, null, revision, Instant.now());
    }
}
