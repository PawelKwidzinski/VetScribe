package com.vetassistant.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.vetassistant.privacy.RamPurgeable;
import com.vetassistant.session.rooms.SessionBufferRegistry;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class RecordingLifecycleControllerTest {
    @Autowired private MockMvc mockMvc;
    @Autowired private SessionBufferRegistry bufferRegistry;

    @Test
    void shouldEndAndCancelRecordingWithBufferPurge() throws Exception {
        // AC-3: lifecycle hooks reach backend end/cancel and cancel purges volatile buffers.
        String endedSession = createAndStart();
        mockMvc.perform(post("/api/sessions/{id}/recording/end", endedSession).secure(true))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.recordingState").value("ENDED"));

        String cancelledSession = createAndStart();
        List<String> audio = new ArrayList<>(List.of("pcm"));
        RamPurgeable buffer =
                () -> {
                    audio.clear();
                };
        bufferRegistry.register(UUID.fromString(cancelledSession), buffer);
        mockMvc.perform(post("/api/sessions/{id}/recording/cancel", cancelledSession).secure(true))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.recordingState").value("CANCELLED"));
        assertThat(audio).isEmpty();
    }

    private String createAndStart() throws Exception {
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
