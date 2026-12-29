package com.vetassistant.web;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.vetassistant.asrorchestration.AsrSidecarException;
import com.vetassistant.asrorchestration.AsrTranscriptStore;
import com.vetassistant.asrorchestration.IncrementalAsrService;
import com.vetassistant.notegeneration.SoapDraft;
import com.vetassistant.notegeneration.SoapSynthesisService;
import com.vetassistant.privacy.AuditLogWriter;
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
class RecordingEndControllerTest {
    @Autowired private MockMvc mockMvc;
    @Autowired private AsrTranscriptStore transcripts;
    @MockitoBean private IncrementalAsrService asrService;
    @MockitoBean private SoapSynthesisService synthesisService;
    @MockitoBean private AuditLogWriter auditLogWriter;

    @Test
    void shouldReturnDrainSynthesisResultContract() throws Exception {
        String sessionId = createRecording();
        UUID id = UUID.fromString(sessionId);
        transcripts.add(id, 1, 0, 100, "Puls 14,2");
        when(asrService.processRoom(any(), anyInt())).thenReturn(List.of());
        when(synthesisService.synthesize(any()))
                .thenReturn(
                        new SoapDraft(
                                UUID.randomUUID(),
                                id,
                                "",
                                "Puls 14,2",
                                "",
                                "",
                                false,
                                null,
                                0,
                                Instant.now()));

        mockMvc.perform(post("/api/sessions/{id}/recording/end", id).secure(true))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.recordingState").value("ENDED"))
                .andExpect(jsonPath("$.soapDraft.sectionO").value("Puls 14,2"))
                .andExpect(jsonPath("$.drainLatencyMs").exists())
                .andExpect(jsonPath("$.timeToSoapMs").exists())
                .andExpect(jsonPath("$.metrics").isArray());
    }

    @Test
    void shouldMapSidecarTimeoutWithoutDiscardingTranscript() throws Exception {
        String sessionId = createRecording();
        UUID id = UUID.fromString(sessionId);
        transcripts.add(id, 1, 0, 100, "Puls 14,2");
        when(asrService.processRoom(any(), anyInt()))
                .thenThrow(new AsrSidecarException("timeout", true, null));

        mockMvc.perform(post("/api/sessions/{id}/recording/end", id).secure(true))
                .andExpect(status().isGatewayTimeout())
                .andExpect(jsonPath("$.error").value("ASR_TIMEOUT"));
        org.assertj.core.api.Assertions.assertThat(transcripts.hasTranscript(id)).isTrue();
    }

    private String createRecording() throws Exception {
        String created =
                mockMvc.perform(
                                post("/api/sessions")
                                        .secure(true)
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content("{\"roomId\":1,\"species\":\"Dog\"}"))
                        .andExpect(status().isCreated())
                        .andReturn()
                        .getResponse()
                        .getContentAsString();
        String sessionId = JsonPath.read(created, "$.sessionId");
        mockMvc.perform(
                        post("/api/sessions/{id}/consent", sessionId)
                                .secure(true)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"clauseVersion\":\"v1.3\",\"consentConfirmed\":true}"))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/sessions/{id}/recording/start", sessionId).secure(true))
                .andExpect(status().isOk());
        return sessionId;
    }
}
