package com.vetassistant.web;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vetassistant.config.tls.HardwareProfile;
import com.vetassistant.notegeneration.SoloVulkanSwapGate;
import com.vetassistant.notegeneration.SynthesisCoordinator;
import com.vetassistant.session.rooms.ConsentState;
import com.vetassistant.session.rooms.RecordingState;
import com.vetassistant.session.rooms.RoomAudioRingBufferRegistry;
import com.vetassistant.session.rooms.RoomContextRegistry;
import com.vetassistant.session.rooms.RoomStatusService;
import com.vetassistant.session.rooms.Session;
import com.vetassistant.session.rooms.SessionRepository;
import com.vetassistant.session.rooms.Species;
import com.vetassistant.session.rooms.TabLeaseService;
import com.vetassistant.session.rooms.TranscriptRepository;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class RoomStatusControllerTest {
    @Test
    void shouldReturnOpenApiRoomStatusAnd404ForInvalidRoom() throws Exception {
        // AC-048-3: status includes occupancy, lease and session state; invalid rooms are 404.
        SessionRepository sessions = new SessionRepository();
        RoomContextRegistry contexts = new RoomContextRegistry();
        TabLeaseService leases = new TabLeaseService(sessions, contexts);
        RoomStatusService statusService =
                new RoomStatusService(
                        sessions,
                        leases,
                        new RoomAudioRingBufferRegistry(),
                        new TranscriptRepository());
        UUID sessionId = UUID.randomUUID();
        sessions.save(
                new Session(
                        sessionId,
                        2,
                        Species.Cat,
                        ConsentState.CONSENT_GRANTED,
                        "v1.3",
                        Instant.now(),
                        false,
                        true,
                        RecordingState.RECORDING,
                        null,
                        Instant.now(),
                        null,
                        false));
        MockMvc mockMvc =
                MockMvcBuilders.standaloneSetup(
                                new RoomStatusController(
                                        statusService,
                                        new SynthesisCoordinator(
                                                HardwareProfile.RTX_CUDA,
                                                new SoloVulkanSwapGate())))
                        .build();

        mockMvc.perform(get("/api/rooms/{roomId}", 2))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.roomId").value(2))
                .andExpect(jsonPath("$.route").value("/rooms/2"))
                .andExpect(jsonPath("$.occupancy").value(true))
                .andExpect(jsonPath("$.activeSessionId").value(sessionId.toString()))
                .andExpect(jsonPath("$.sessionState").value("RECORDING"))
                .andExpect(jsonPath("$.synthesisQueuePosition").doesNotExist())
                .andExpect(jsonPath("$.tabLeaseToken").doesNotExist())
                .andExpect(jsonPath("$.tabLocked").value(false))
                .andExpect(jsonPath("$.lockBannerVisible").value(false));
        mockMvc.perform(get("/api/rooms/{roomId}", 99)).andExpect(status().isNotFound());
        mockMvc.perform(get("/api/rooms/not-a-room")).andExpect(status().isNotFound());
    }
}
