package com.vetassistant.architecture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.vetassistant.consent.ConsentRegistrationRequest;
import com.vetassistant.consent.ConsentService;
import com.vetassistant.privacy.AuditEvent;
import com.vetassistant.privacy.AuditEventType;
import com.vetassistant.privacy.AuditLogWriter;
import com.vetassistant.privacy.RamPurgeHelper;
import com.vetassistant.privacy.RamPurgeResult;
import com.vetassistant.session.rooms.ConsentState;
import com.vetassistant.session.rooms.RecordingState;
import com.vetassistant.session.rooms.RoomAudioRingBuffer;
import com.vetassistant.session.rooms.Session;
import com.vetassistant.session.rooms.SessionBufferRegistry;
import com.vetassistant.session.rooms.SessionRepository;
import com.vetassistant.session.rooms.Species;
import com.vetassistant.session.rooms.WebSocketSessionRegistry;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
class AuditLogEndpointTest {
    private static final String[] REQUIRED_FIELDS = {
        "eventId",
        "timestamp",
        "sessionId",
        "eventType",
        "durationSeconds",
        "purgeLatencyMs",
        "status",
        "consentClauseVersion"
    };

    @Autowired private MockMvc mockMvc;
    @Autowired private AuditLogWriter auditLogWriter;

    @Test
    void shouldReturnSanitizedConsentAndPurgeEvidenceWithEveryRequiredField() throws Exception {
        UUID sessionId = UUID.randomUUID();
        AuditEvent granted = event(sessionId, AuditEventType.CONSENT_GRANTED, "SUCCESS", "v1.3");
        AuditEvent revoked = event(sessionId, AuditEventType.CONSENT_REVOKED, "SUCCESS", "v1.3");
        AuditEvent purged =
                AuditEvent.ramPurgedSuccess(
                        sessionId, new RamPurgeResult(7L, Instant.parse("2026-01-01T00:00:07Z")));
        auditLogWriter.write(granted);
        auditLogWriter.write(revoked);
        auditLogWriter.write(purged);

        MvcResult result =
                mockMvc.perform(
                                get("/api/audit/logs")
                                        .secure(true)
                                        .param("sessionId", sessionId.toString()))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.events", hasSize(3)))
                        .andExpect(jsonPath("$.events[0].eventType").value("CONSENT_GRANTED"))
                        .andExpect(jsonPath("$.events[0].consentClauseVersion").value("v1.3"))
                        .andExpect(jsonPath("$.events[1].eventType").value("CONSENT_REVOKED"))
                        .andExpect(jsonPath("$.events[2].status").value("RAM_PURGED_SUCCESS"))
                        .andExpect(jsonPath("$.events[2].purgeLatencyMs").value(7))
                        .andReturn();

        String response = result.getResponse().getContentAsString();
        List<Map<String, Object>> events = JsonPath.read(response, "$.events");
        for (Map<String, Object> event : events) {
            assertThat(event).containsKeys(REQUIRED_FIELDS);
        }
        assertThat(response)
                .doesNotContain(
                        "ownerName",
                        "petName",
                        "microchipId",
                        "transcriptText",
                        "clinicalData",
                        "Alice",
                        "Rex",
                        "12345678901234567");
    }

    @Test
    void shouldReadEvidenceProducedByConsentGrantRevocationAndPurge() throws Exception {
        UUID sessionId = UUID.randomUUID();
        SessionRepository sessions = new SessionRepository();
        sessions.save(
                new Session(
                        sessionId,
                        1,
                        Species.Dog,
                        ConsentState.AWAITING_CONSENT,
                        null,
                        null,
                        false,
                        null,
                        RecordingState.ENDED,
                        null,
                        null,
                        null,
                        false));
        SessionBufferRegistry buffers = new SessionBufferRegistry(new RamPurgeHelper());
        buffers.register(sessionId, new RoomAudioRingBuffer(1, 128));
        ConsentService consentService =
                new ConsentService(
                        sessions, auditLogWriter, buffers, new WebSocketSessionRegistry());
        consentService.register(sessionId, new ConsentRegistrationRequest("v1.3", true));

        consentService.revoke(sessionId);

        MvcResult result =
                mockMvc.perform(
                                get("/api/audit/logs")
                                        .secure(true)
                                        .param("sessionId", sessionId.toString()))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.events", hasSize(3)))
                        .andExpect(jsonPath("$.events[0].eventType").value("CONSENT_GRANTED"))
                        .andExpect(jsonPath("$.events[0].consentClauseVersion").value("v1.3"))
                        .andExpect(jsonPath("$.events[1].eventType").value("CONSENT_REVOKED"))
                        .andExpect(jsonPath("$.events[1].consentClauseVersion").value("v1.3"))
                        .andExpect(jsonPath("$.events[2].status").value("RAM_PURGED_SUCCESS"))
                        .andExpect(
                                jsonPath("$.events[2].purgeLatencyMs")
                                        .value(org.hamcrest.Matchers.lessThan(1000)))
                        .andReturn();
        List<Map<String, Object>> events =
                JsonPath.read(result.getResponse().getContentAsString(), "$.events");
        for (Map<String, Object> event : events) {
            assertThat(event).containsKeys(REQUIRED_FIELDS);
        }
    }

    @Test
    void shouldFilterBySessionAndApplyOneBasedPagination() throws Exception {
        UUID sessionId = UUID.randomUUID();
        UUID otherSessionId = UUID.randomUUID();
        AuditEvent first = event(sessionId, AuditEventType.SESSION_START, "SUCCESS", null);
        AuditEvent second = event(sessionId, AuditEventType.RECORDING_STOP, "SUCCESS", null);
        AuditEvent other = event(otherSessionId, AuditEventType.SESSION_START, "SUCCESS", null);
        auditLogWriter.write(first);
        auditLogWriter.write(second);
        auditLogWriter.write(other);

        mockMvc.perform(
                        get("/api/audit/logs")
                                .secure(true)
                                .param("sessionId", sessionId.toString())
                                .param("page", "1")
                                .param("limit", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.events", hasSize(1)))
                .andExpect(jsonPath("$.events[0].eventId").value(first.eventId().toString()));

        mockMvc.perform(
                        get("/api/audit/logs")
                                .secure(true)
                                .param("sessionId", sessionId.toString())
                                .param("page", "2")
                                .param("limit", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.events", hasSize(1)))
                .andExpect(jsonPath("$.events[0].eventId").value(second.eventId().toString()));
    }

    @Test
    void shouldRejectInvalidPaginationAndMalformedParameters() throws Exception {
        String[] invalidQueries = {
            "page=0", "page=-1", "limit=0", "limit=101", "page=abc", "limit=abc"
        };
        for (String query : invalidQueries) {
            mockMvc.perform(get("/api/audit/logs?" + query).secure(true))
                    .andExpect(status().isBadRequest());
        }
        mockMvc.perform(get("/api/audit/logs").secure(true).param("sessionId", "not-a-uuid"))
                .andExpect(status().isBadRequest());
    }

    private static AuditEvent event(
            UUID sessionId, AuditEventType type, String status, String clauseVersion) {
        return new AuditEvent(
                UUID.randomUUID(),
                Instant.now(),
                sessionId,
                type,
                12,
                BigDecimal.valueOf(7),
                status,
                clauseVersion);
    }
}
