package com.vetassistant.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.vetassistant.privacy.AuditEvent;
import com.vetassistant.privacy.AuditLogWriter;
import com.vetassistant.privacy.RamPurgeable;
import com.vetassistant.session.rooms.RoomAudioRingBufferRegistry;
import com.vetassistant.session.rooms.SessionBufferRegistry;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class RecordingCockpitControllerTest {
    @Autowired private MockMvc mockMvc;
    @Autowired private RoomAudioRingBufferRegistry rooms;
    @Autowired private SessionBufferRegistry bufferRegistry;
    @MockitoBean private AuditLogWriter auditLogWriter;

    @Test
    void shouldRenderCockpitEnableStartAfterConsentAndDrainOnEnd() throws Exception {
        // AC-1/AC-3: Start is consent-gated and End drains queued audio before ending.
        String sessionId = createSession(true);

        mockMvc.perform(get("/rooms/1/recording").param("sessionId", sessionId).secure(true))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("recording-state-badge")))
                .andExpect(content().string(containsString("Start")))
                .andExpect(content().string(containsString("End Consultation")))
                .andExpect(content().string(containsString("Cancel")))
                .andExpect(
                        content().string(org.hamcrest.Matchers.not(containsString("disabled\n"))));

        mockMvc.perform(post("/api/sessions/{id}/recording/start", sessionId).secure(true))
                .andExpect(status().isOk());
        rooms.get(1).offer(new byte[] {1, 0});
        mockMvc.perform(post("/api/sessions/{id}/recording/end", sessionId).secure(true))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.recordingState").value("ENDED"));
        assertThat(rooms.get(1).queuePendingCount()).isZero();
    }

    @Test
    void shouldDisableStartWithoutConsentAndPurgeAllBuffersOnCancel() throws Exception {
        // AC-1/AC-2: Start stays disabled without consent; Cancel purges every registered buffer.
        String pendingSession = createSession(false);
        mockMvc.perform(get("/rooms/1/recording").param("sessionId", pendingSession).secure(true))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("disabled\n")));

        String sessionId = createSession(true);
        mockMvc.perform(post("/api/sessions/{id}/recording/start", sessionId).secure(true))
                .andExpect(status().isOk());
        List<List<String>> buffers = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            List<String> values = new ArrayList<>(List.of("value" + i));
            buffers.add(values);
            RamPurgeable buffer =
                    () -> {
                        values.clear();
                    };
            bufferRegistry.register(UUID.fromString(sessionId), buffer);
        }
        mockMvc.perform(post("/api/sessions/{id}/recording/cancel", sessionId).secure(true))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.recordingState").value("CANCELLED"));
        assertThat(buffers).allSatisfy(List::isEmpty);

        ArgumentCaptor<AuditEvent> events = ArgumentCaptor.forClass(AuditEvent.class);
        org.mockito.Mockito.verify(auditLogWriter, org.mockito.Mockito.atLeastOnce())
                .write(events.capture());
        assertThat(events.getAllValues())
                .anySatisfy(event -> assertThat(event.status()).isEqualTo("RAM_PURGED_SUCCESS"));
    }

    private String createSession(boolean consent) throws Exception {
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
        if (consent) {
            mockMvc.perform(
                            post("/api/sessions/{id}/consent", sessionId)
                                    .secure(true)
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .content(
                                            "{\"clauseVersion\":\"v1.3\",\"consentConfirmed\":true}"))
                    .andExpect(status().isOk());
        }
        return sessionId;
    }
}
