package com.vetassistant.web;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vetassistant.session.rooms.RoomContextRegistry;
import com.vetassistant.session.rooms.SessionRepository;
import com.vetassistant.session.rooms.SessionService;
import com.vetassistant.session.rooms.TabLease;
import com.vetassistant.session.rooms.TabLeaseService;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class SessionLeaseBindingControllerTest {
    private TabLeaseService leases;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        SessionRepository sessions = new SessionRepository();
        leases = new TabLeaseService(sessions, new RoomContextRegistry());
        SessionService service = new SessionService(sessions, leases, new RoomContextRegistry());
        mockMvc =
                MockMvcBuilders.standaloneSetup(
                                new SessionController(
                                        service,
                                        Mockito.mock(
                                                com.vetassistant.session.rooms
                                                        .RecordingLifecycleService.class),
                                        null))
                        .build();
    }

    @Test
    void shouldBindHttpSessionCreationToTheSuppliedLease() throws Exception {
        TabLease lease = leases.acquire(1, UUID.randomUUID());

        mockMvc.perform(
                        post("/api/sessions")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        "{\"roomId\":1,\"species\":\"Dog\",\"leaseToken\":\""
                                                + lease.leaseToken()
                                                + "\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.leaseToken").value(lease.leaseToken().toString()));
    }

    @Test
    void shouldRejectConflictingHttpSessionLease() throws Exception {
        leases.acquire(1, UUID.randomUUID());

        mockMvc.perform(
                        post("/api/sessions")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        "{\"roomId\":1,\"species\":\"Dog\",\"leaseToken\":\""
                                                + UUID.randomUUID()
                                                + "\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("ROOM_LOCKED"))
                .andExpect(jsonPath("$.lockBannerVisible").value(true));
    }
}
