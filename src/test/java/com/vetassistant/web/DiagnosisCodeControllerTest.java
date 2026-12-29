package com.vetassistant.web;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vetassistant.dictionary.DiagnosisCatalog;
import com.vetassistant.dictionary.DiagnosisCatalogLoader;
import com.vetassistant.dictionary.DiagnosisCodeRepository;
import com.vetassistant.dictionary.DiagnosisCodeService;
import com.vetassistant.session.rooms.ConsentState;
import com.vetassistant.session.rooms.RecordingState;
import com.vetassistant.session.rooms.Session;
import com.vetassistant.session.rooms.SessionRepository;
import com.vetassistant.session.rooms.Species;
import java.io.IOException;
import java.nio.file.Path;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class DiagnosisCodeControllerTest {
    private SessionRepository sessions;
    private DiagnosisCodeService service;
    private MockMvc mvc;

    @BeforeEach
    void setUp() throws IOException {
        DiagnosisCatalog catalog =
                new DiagnosisCatalogLoader().load(Path.of("assets/srw-vet-pl.csv"));
        sessions = new SessionRepository();
        service = new DiagnosisCodeService(catalog, new DiagnosisCodeRepository(), sessions);
        mvc = MockMvcBuilders.standaloneSetup(new DiagnosisCodeController(service)).build();
    }

    @Test
    void shouldCreateGroundedDiagnosisCode() throws Exception {
        // AC-1: POST validates and returns a grounded catalog-derived entry.
        UUID sessionId = UUID.randomUUID();
        sessions.save(session(sessionId, false));

        mvc.perform(
                        post("/api/sessions/{sessionId}/diagnosis-codes", sessionId)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"srwCode\":\"SRW-STO-001\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.sessionId").value(sessionId.toString()))
                .andExpect(jsonPath("$.srwCode").value("SRW-STO-001"))
                .andExpect(jsonPath("$.veNomCode").value("Periodontal disease"))
                .andExpect(jsonPath("$.officialPolishName").value("Choroba przyzębia"))
                .andExpect(jsonPath("$.latinName").value("Morbus periodontalis"))
                .andExpect(jsonPath("$.species").value("Pies / Kot"))
                .andExpect(jsonPath("$.validated").value(true));
    }

    @Test
    void shouldRejectUnknownDiagnosisCode() throws Exception {
        // AC-2: unknown codes produce the specified client error.
        UUID sessionId = UUID.randomUUID();
        sessions.save(session(sessionId, false));

        mvc.perform(
                        post("/api/sessions/{sessionId}/diagnosis-codes", sessionId)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"srwCode\":\"UNKNOWN\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("DIAGNOSIS_CODE_UNKNOWN"));
    }

    @Test
    void shouldReturnValidatedGroundedDiagnosisCodes() throws Exception {
        // AC-3: GET exposes the validated entries needed for approved export.
        UUID sessionId = UUID.randomUUID();
        sessions.save(session(sessionId, false));
        service.addDiagnosisCode(sessionId, "SRW-STO-001");

        mvc.perform(get("/api/sessions/{sessionId}/diagnosis-codes", sessionId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.entries.length()").value(1))
                .andExpect(jsonPath("$.entries[0].srwCode").value("SRW-STO-001"))
                .andExpect(jsonPath("$.entries[0].veNomCode").value("Periodontal disease"))
                .andExpect(jsonPath("$.entries[0].validated").value(true));
    }

    @Test
    void shouldRejectApprovedSessionEdit() throws Exception {
        // AC-3: approved sessions reject diagnosis edits with the SOAP lock code.
        UUID sessionId = UUID.randomUUID();
        sessions.save(session(sessionId, true));

        mvc.perform(
                        post("/api/sessions/{sessionId}/diagnosis-codes", sessionId)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"srwCode\":\"SRW-STO-001\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("SOAP_APPROVED_LOCKED"));
    }

    @Test
    void shouldReturnNotFoundForUnknownSession() throws Exception {
        mvc.perform(get("/api/sessions/{sessionId}/diagnosis-codes", UUID.randomUUID()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("SESSION_NOT_FOUND"));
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
}
