package com.vetassistant.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.vetassistant.session.rooms.ConsentState;
import com.vetassistant.session.rooms.RecordingState;
import com.vetassistant.session.rooms.RoomContextRegistry;
import com.vetassistant.session.rooms.RoomLeaseController;
import com.vetassistant.session.rooms.Session;
import com.vetassistant.session.rooms.SessionRepository;
import com.vetassistant.session.rooms.Species;
import com.vetassistant.session.rooms.TabLease;
import com.vetassistant.session.rooms.TabLeaseService;
import com.vetassistant.session.rooms.TranscriptRepository;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class RoomLeaseControllerTest {
    private SessionRepository sessions;
    private RoomContextRegistry contexts;
    private TranscriptRepository transcripts;
    private TabLeaseService leases;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        sessions = new SessionRepository();
        contexts = new RoomContextRegistry();
        transcripts = new TranscriptRepository();
        leases = new TabLeaseService(sessions, contexts);
        mockMvc = MockMvcBuilders.standaloneSetup(new RoomLeaseController(leases)).build();
    }

    @Test
    void shouldAcquireConflictTakeoverAndAuthorizedReleaseWithoutClobberingVisit()
            throws Exception {
        // AC-050-1/2/3: UUID capabilities, ROOM_LOCKED banner, atomic takeover and release.
        UUID holder = UUID.randomUUID();
        MvcResult acquired =
                mockMvc.perform(
                                post("/api/rooms/{roomId}/lease", 1)
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content("{\"holderTabToken\":\"" + holder + "\"}"))
                        .andExpect(status().isCreated())
                        .andExpect(jsonPath("$.leaseToken").isString())
                        .andExpect(jsonPath("$.holderTabToken").value(holder.toString()))
                        .andExpect(jsonPath("$.locked").value(true))
                        .andExpect(jsonPath("$.lockBannerVisible").value(true))
                        .andReturn();
        UUID oldLeaseToken =
                UUID.fromString(
                        JsonPath.read(acquired.getResponse().getContentAsString(), "$.leaseToken"));
        UUID sessionId = UUID.randomUUID();
        Session active =
                new Session(
                        sessionId,
                        1,
                        Species.Dog,
                        ConsentState.CONSENT_GRANTED,
                        "v1.3",
                        Instant.now(),
                        false,
                        true,
                        RecordingState.RECORDING,
                        oldLeaseToken,
                        Instant.now(),
                        null,
                        false);
        sessions.save(active);
        transcripts.addSegment(sessionId, "preserve this transcript");
        contexts.update(
                1,
                context ->
                        new com.vetassistant.session.rooms.RoomContext(
                                1, sessionId, 2, oldLeaseToken, true));

        mockMvc.perform(
                        post("/api/rooms/{roomId}/lease", 1)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"holderTabToken\":\"" + UUID.randomUUID() + "\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("ROOM_LOCKED"))
                .andExpect(jsonPath("$.lockBannerVisible").value(true));

        UUID newHolder = UUID.randomUUID();
        MvcResult takenOver =
                mockMvc.perform(
                                post("/api/rooms/{roomId}/lease/takeover", 1)
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content(
                                                "{\"holderTabToken\":\""
                                                        + newHolder
                                                        + "\",\"leaseToken\":\""
                                                        + oldLeaseToken
                                                        + "\",\"confirm\":true}"))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.holderTabToken").value(newHolder.toString()))
                        .andReturn();
        UUID newLeaseToken =
                UUID.fromString(
                        JsonPath.read(
                                takenOver.getResponse().getContentAsString(), "$.leaseToken"));
        assertThat(newLeaseToken).isNotEqualTo(oldLeaseToken);
        Session preserved = sessions.findById(sessionId).orElseThrow();
        assertThat(preserved.recordingState()).isEqualTo(RecordingState.RECORDING);
        assertThat(preserved.leaseToken()).isEqualTo(newLeaseToken);
        assertThat(transcripts.getSegments(sessionId)).containsExactly("preserve this transcript");
        assertThat(contexts.get(1).synthesisQueuePosition()).isEqualTo(2);
        assertThat(contexts.get(1).activeSessionId()).isEqualTo(sessionId);

        mockMvc.perform(
                        delete("/api/rooms/{roomId}/lease", 1)
                                .param("leaseToken", oldLeaseToken.toString()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("ROOM_LOCKED"));
        assertThat(leases.find(1)).isPresent();

        mockMvc.perform(
                        delete("/api/rooms/{roomId}/lease", 1)
                                .param("leaseToken", newLeaseToken.toString()))
                .andExpect(status().isNoContent());
        assertThat(leases.find(1)).isEmpty();
        assertThat(sessions.findById(sessionId).orElseThrow().recordingState())
                .isEqualTo(RecordingState.RECORDING);
    }

    @Test
    void shouldAllowOnlyOneTakeoverForTheSameCurrentToken() throws Exception {
        // AC-050-2: compare-and-swap takeover cannot overwrite a newer lease concurrently.
        UUID oldHolder = UUID.randomUUID();
        TabLease acquired = leases.acquire(1, oldHolder);
        UUID sessionId = UUID.randomUUID();
        sessions.save(
                new Session(
                        sessionId,
                        1,
                        Species.Dog,
                        ConsentState.CONSENT_GRANTED,
                        "v1.3",
                        Instant.now(),
                        false,
                        true,
                        RecordingState.RECORDING,
                        acquired.leaseToken(),
                        Instant.now(),
                        null,
                        false));
        int attempts = 2;
        ExecutorService executor = Executors.newFixedThreadPool(attempts);
        CountDownLatch ready = new CountDownLatch(attempts);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Boolean>> results = new ArrayList<>();
        try {
            for (int i = 0; i < attempts; i++) {
                UUID newHolder = UUID.randomUUID();
                results.add(
                        executor.submit(() -> {
                            ready.countDown();
                            start.await();
                            try {
                                leases.takeover(1, newHolder, acquired.leaseToken(), true);
                                return true;
                            } catch (RuntimeException exception) {
                                assertThat(exception).hasMessageContaining("ROOM_LOCKED");
                                return false;
                            }
                        }));
            }
            assertThat(ready.await(2, TimeUnit.SECONDS)).isTrue();
            start.countDown();
            int winners = 0;
            for (Future<Boolean> result : results) {
                if (result.get(2, TimeUnit.SECONDS)) {
                    winners++;
                }
            }
            assertThat(winners).isEqualTo(1);
            assertThat(sessions.findById(sessionId).orElseThrow().recordingState())
                    .isEqualTo(RecordingState.RECORDING);
        } finally {
            start.countDown();
            executor.shutdownNow();
        }
    }

    @Test
    void shouldAllowOnlyOneWinnerForConcurrentAcquire() throws Exception {
        // AC-050-1: atomic single-session lease under concurrent browser attempts.
        int attempts = 8;
        ExecutorService executor = Executors.newFixedThreadPool(attempts);
        CountDownLatch ready = new CountDownLatch(attempts);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Boolean>> results = new ArrayList<>();
        try {
            for (int i = 0; i < attempts; i++) {
                UUID holder = UUID.randomUUID();
                results.add(
                        executor.submit(() -> {
                            ready.countDown();
                            start.await();
                            try {
                                leases.acquire(1, holder);
                                return true;
                            } catch (RuntimeException exception) {
                                assertThat(exception).hasMessageContaining("ROOM_LOCKED");
                                return false;
                            }
                        }));
            }
            assertThat(ready.await(2, TimeUnit.SECONDS)).isTrue();
            start.countDown();
            int winners = 0;
            for (Future<Boolean> result : results) {
                if (result.get(2, TimeUnit.SECONDS)) {
                    winners++;
                }
            }
            assertThat(winners).isEqualTo(1);
            assertThat(leases.find(1)).isPresent();
        } finally {
            start.countDown();
            executor.shutdownNow();
        }
    }
}
