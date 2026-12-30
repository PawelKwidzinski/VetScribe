package com.vetassistant.web;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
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
import com.vetassistant.session.rooms.TabLease;
import com.vetassistant.session.rooms.TabLeaseService;
import com.vetassistant.session.rooms.TranscriptRepository;
import gg.jte.TemplateEngine;
import gg.jte.output.StringOutput;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class RoomDashboardControllerTest {
    @Test
    void shouldReturnExactlyThreeRoomCardsWithVolatileStatusAndRoutes() throws Exception {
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
        TabLease lease = leases.acquire(2, UUID.randomUUID());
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
                        lease.leaseToken(),
                        Instant.now(),
                        null,
                        false));
        TemplateEngine templates = mock(TemplateEngine.class);
        doAnswer(
                        invocation -> {
                            StringOutput output = invocation.getArgument(2);
                            output.writeContent("dashboard");
                            return null;
                        })
                .when(templates)
                .render(
                        org.mockito.Mockito.eq("index.jte"),
                        org.mockito.Mockito.anyMap(),
                        org.mockito.Mockito.any(StringOutput.class));
        MockMvc mockMvc =
                MockMvcBuilders.standaloneSetup(
                                new RoomDashboardController(
                                        statusService,
                                        new SynthesisCoordinator(
                                                HardwareProfile.RTX_CUDA, new SoloVulkanSwapGate()),
                                        templates))
                        .build();

        mockMvc.perform(get("/api/rooms"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rooms.length()").value(3))
                .andExpect(jsonPath("$.rooms[0].roomId").value(1))
                .andExpect(jsonPath("$.rooms[1].roomId").value(2))
                .andExpect(jsonPath("$.rooms[2].roomId").value(3))
                .andExpect(jsonPath("$.rooms[1].route").value("/rooms/2"))
                .andExpect(jsonPath("$.rooms[1].occupancy").value(true))
                .andExpect(jsonPath("$.rooms[1].activeSessionId").value(sessionId.toString()))
                .andExpect(jsonPath("$.rooms[1].sessionState").value("RECORDING"))
                .andExpect(jsonPath("$.rooms[1].tabLocked").value(true))
                .andExpect(jsonPath("$.rooms[1].lockBannerVisible").value(true))
                .andExpect(jsonPath("$.rooms[0].occupancy").value(false))
                .andExpect(jsonPath("$.rooms[2].occupancy").value(false));

        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("dashboard")));
        mockMvc.perform(get("/rooms"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("dashboard")));
    }
}
