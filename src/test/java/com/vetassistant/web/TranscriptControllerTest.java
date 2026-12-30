package com.vetassistant.web;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vetassistant.asrorchestration.AsrTranscriptStore;
import com.vetassistant.asrorchestration.TranscriptSegment;
import com.vetassistant.session.rooms.Session;
import com.vetassistant.session.rooms.SessionRepository;
import com.vetassistant.session.rooms.SpeakerRole;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class TranscriptControllerTest {
    @Test
    void shouldReturnOrderedTranscriptSegments() throws Exception {
        UUID sessionId = UUID.randomUUID();
        AsrTranscriptStore store = mock(AsrTranscriptStore.class);
        SessionRepository sessions = mock(SessionRepository.class);
        Session session = mock(Session.class);
        when(sessions.findById(sessionId)).thenReturn(Optional.of(session));
        TranscriptSegment segment =
                new TranscriptSegment(
                        UUID.randomUUID(),
                        sessionId,
                        1,
                        0,
                        "Dzień dobry",
                        0,
                        100,
                        SpeakerRole.UNKNOWN,
                        true);
        when(store.findBySessionId(sessionId)).thenReturn(List.of(segment));
        MockMvc mockMvc =
                MockMvcBuilders.standaloneSetup(new TranscriptController(store, sessions)).build();

        mockMvc.perform(get("/api/sessions/{sessionId}/transcript", sessionId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.segments[0].text").value("Dzień dobry"))
                .andExpect(jsonPath("$.segments[0].sequenceOrder").value(0));
    }

    @Test
    void shouldReturnNotFoundForUnknownSession() throws Exception {
        AsrTranscriptStore store = mock(AsrTranscriptStore.class);
        SessionRepository sessions = mock(SessionRepository.class);
        UUID sessionId = UUID.randomUUID();
        when(sessions.findById(sessionId)).thenReturn(Optional.empty());
        MockMvc mockMvc =
                MockMvcBuilders.standaloneSetup(new TranscriptController(store, sessions)).build();

        mockMvc.perform(get("/api/sessions/{sessionId}/transcript", sessionId))
                .andExpect(status().isNotFound());
    }
}
