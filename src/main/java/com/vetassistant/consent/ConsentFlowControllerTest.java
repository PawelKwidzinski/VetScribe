package com.vetassistant.consent;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class ConsentFlowControllerTest {
    @Autowired private MockMvc mockMvc;

    @Test
    void shouldCreateRegisterRetrieveAndStartSession() throws Exception {
        // AC-1/AC-2/AC-3: volatile session creation, consent registration and retrieval work.
        String created =
                mockMvc.perform(
                                post("/api/sessions")
                                        .secure(true)
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content("{\"roomId\":1,\"species\":\"Dog\"}"))
                        .andExpect(status().isCreated())
                        .andExpect(jsonPath("$.consentState").value("AWAITING_CONSENT"))
                        .andExpect(jsonPath("$.roomId").value(1))
                        .andExpect(jsonPath("$.species").value("Dog"))
                        .andReturn()
                        .getResponse()
                        .getContentAsString();
        String sessionId = JsonPath.read(created, "$.sessionId");

        mockMvc.perform(
                        post("/api/sessions/{id}/consent", sessionId)
                                .secure(true)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"clauseVersion\":\"v1.3\",\"consentConfirmed\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.consentState").value("CONSENT_GRANTED"))
                .andExpect(jsonPath("$.consentClauseVersion").value("v1.3"))
                .andExpect(jsonPath("$.consentTimestamp").isNotEmpty());

        mockMvc.perform(get("/api/sessions/{id}", sessionId).secure(true))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sessionId").value(sessionId))
                .andExpect(jsonPath("$.consentState").value("CONSENT_GRANTED"));

        mockMvc.perform(post("/api/sessions/{id}/recording/start", sessionId).secure(true))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.recordingState").value("RECORDING"));
    }

    @Test
    void shouldRejectInvalidConsentAndMissingConsentTransition() throws Exception {
        // AC-2/AC-4: invalid clause and transitions without consent are refused.
        String created =
                mockMvc.perform(
                                post("/api/sessions")
                                        .secure(true)
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content("{\"roomId\":2,\"species\":\"Cat\"}"))
                        .andExpect(status().isCreated())
                        .andReturn()
                        .getResponse()
                        .getContentAsString();
        String sessionId = JsonPath.read(created, "$.sessionId");

        mockMvc.perform(
                        post("/api/sessions/{id}/consent", sessionId)
                                .secure(true)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"clauseVersion\":\"v2.0\",\"consentConfirmed\":true}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("CONSENT_CLAUSE_INVALID"));

        mockMvc.perform(post("/api/sessions/{id}/recording/start", sessionId).secure(true))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("CONSENT_REQUIRED"));
    }

    @Test
    void shouldReturnNotFoundForUnknownSession() throws Exception {
        mockMvc.perform(
                        get("/api/sessions/{id}", "00000000-0000-0000-0000-000000000000")
                                .secure(true))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("SESSION_NOT_FOUND"));
    }
}
