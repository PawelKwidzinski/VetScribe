package com.vetassistant.consent;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.vetassistant.privacy.AuditEvent;
import com.vetassistant.privacy.AuditLogWriter;
import com.vetassistant.privacy.RamPurgeable;
import com.vetassistant.session.rooms.SessionBufferRegistry;
import com.vetassistant.session.rooms.WebSocketSessionRegistry;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.socket.WebSocketSession;

@SpringBootTest
@AutoConfigureMockMvc
class ConsentRevocationControllerTest {
    @Autowired private MockMvc mockMvc;
    @Autowired private SessionBufferRegistry bufferRegistry;
    @Autowired private WebSocketSessionRegistry webSocketRegistry;
    @MockitoBean private AuditLogWriter auditLogWriter;

    @Test
    void shouldRevokeConsentPurgeBuffersCloseSocketAndWriteEvidence() throws Exception {
        // AC-1/AC-2/AC-3: revocation purges RAM, closes capture and records sanitized evidence.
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

        List<String> audio = new ArrayList<>(List.of("pcm"));
        List<String> transcript = new ArrayList<>(List.of("text"));
        RamPurgeable audioBuffer =
                () -> {
                    audio.clear();
                };
        RamPurgeable transcriptBuffer =
                () -> {
                    transcript.clear();
                };
        bufferRegistry.register(java.util.UUID.fromString(sessionId), audioBuffer);
        bufferRegistry.register(java.util.UUID.fromString(sessionId), transcriptBuffer);
        WebSocketSession webSocket = mock(WebSocketSession.class);
        webSocketRegistry.register(java.util.UUID.fromString(sessionId), webSocket);

        String revoked =
                mockMvc.perform(post("/api/sessions/{id}/consent/revoke", sessionId).secure(true))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.consentState").value("CONSENT_REVOKED"))
                        .andExpect(jsonPath("$.recordingState").value("PURGED"))
                        .andExpect(jsonPath("$.purgeStatus").value("RAM_PURGED_SUCCESS"))
                        .andExpect(jsonPath("$.bannerCitation").value("RODO Art. 17"))
                        .andExpect(jsonPath("$.clinicianNoteButtonAvailable").value(true))
                        .andReturn()
                        .getResponse()
                        .getContentAsString();
        double purgeLatency = JsonPath.read(revoked, "$.purgeLatencyMs");
        assertThat(purgeLatency).isLessThan(1000.0);
        assertThat(audio).isEmpty();
        assertThat(transcript).isEmpty();
        verify(webSocket)
                .close(org.mockito.ArgumentMatchers.argThat(status -> status.getCode() == 4403));

        ArgumentCaptor<AuditEvent> events = ArgumentCaptor.forClass(AuditEvent.class);
        verify(auditLogWriter, org.mockito.Mockito.atLeastOnce()).write(events.capture());
        assertThat(events.getAllValues())
                .anySatisfy(event -> {
                    assertThat(event.status()).isEqualTo("RAM_PURGED_SUCCESS");
                    assertThat(event.purgeLatencyMs().doubleValue()).isLessThan(1000.0);
                });

        mockMvc.perform(get("/api/sessions/{id}", sessionId).secure(true))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.consentState").value("CONSENT_REVOKED"))
                .andExpect(jsonPath("$.recordingState").value("PURGED"));
        mockMvc.perform(post("/api/sessions/{id}/recording/start", sessionId).secure(true))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("CONSENT_REQUIRED"));
    }

    @Test
    void shouldRenderRevocationBannerCitation() throws Exception {
        mockMvc.perform(get("/rooms/1").secure(true))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("RODO Art. 17")));
    }
}
