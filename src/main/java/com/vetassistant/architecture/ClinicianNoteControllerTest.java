package com.vetassistant.architecture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.vetassistant.audioingest.AudioIngestService;
import com.vetassistant.privacy.AuditEvent;
import com.vetassistant.privacy.AuditLogWriter;
import java.nio.ByteBuffer;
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
class ClinicianNoteControllerTest {
    @Autowired private MockMvc mockMvc;
    @Autowired private AudioIngestService audioIngestService;
    @MockitoBean private AuditLogWriter auditLogWriter;

    @Test
    void shouldCreateClinicianOnlySessionLockAudioAndGuardRegeneration() throws Exception {
        // AC-1/AC-2/AC-3: clinician-only state, audit, audio lock and no-transcript guard.
        String created =
                mockMvc.perform(
                                post("/api/sessions/clinician-note")
                                        .secure(true)
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content("{\"roomId\":1,\"species\":\"Dog\"}"))
                        .andExpect(status().isCreated())
                        .andExpect(jsonPath("$.clinicianOnly").value(true))
                        .andExpect(jsonPath("$.oralConsent").doesNotExist())
                        .andExpect(jsonPath("$.consentState").value("CONSENT_REVOKED"))
                        .andExpect(jsonPath("$.recordingState").value("AWAITING_APPROVAL"))
                        .andReturn()
                        .getResponse()
                        .getContentAsString();
        String sessionId = JsonPath.read(created, "$.sessionId");

        ArgumentCaptor<AuditEvent> events = ArgumentCaptor.forClass(AuditEvent.class);
        org.mockito.Mockito.verify(auditLogWriter, org.mockito.Mockito.atLeastOnce())
                .write(events.capture());
        assertThat(events.getAllValues())
                .anySatisfy(event ->
                        assertThat(event.eventType().name()).isEqualTo("CLINICIAN_NOTE_STARTED"));

        assertThatThrownBy(() ->
                        audioIngestService.ingest(
                                UUID.fromString(sessionId), ByteBuffer.allocate(12)))
                .isInstanceOf(com.vetassistant.session.rooms.ConsentRequiredException.class);

        mockMvc.perform(post("/api/sessions/{id}/soap/regenerate", sessionId).secure(true))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("CLINICIAN_NOTE_NO_TRANSCRIPT"));
    }

    @Test
    void shouldRenderClinicianOnlyButtonOnRevocationBanner() throws Exception {
        mockMvc.perform(get("/rooms/1").secure(true))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("RODO Art. 17")))
                .andExpect(content().string(containsString("Notatka kliniczna")));
    }
}
