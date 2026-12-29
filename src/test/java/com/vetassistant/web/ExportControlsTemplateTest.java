package com.vetassistant.web;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vetassistant.notegeneration.ApprovedExportSnapshot;
import com.vetassistant.notegeneration.ApprovedExportSnapshotRepository;
import com.vetassistant.notegeneration.SoapDraft;
import com.vetassistant.session.rooms.ConsentState;
import com.vetassistant.session.rooms.RecordingState;
import com.vetassistant.session.rooms.Session;
import com.vetassistant.session.rooms.SessionRepository;
import com.vetassistant.session.rooms.Species;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class ExportControlsTemplateTest {
    @Autowired private MockMvc mockMvc;
    @Autowired private SessionRepository sessions;
    @Autowired private ApprovedExportSnapshotRepository snapshots;

    @Test
    void shouldDisableFullAndSectionExportBeforeApproval() throws Exception {
        UUID sessionId = prepareSession(false);

        mockMvc.perform(
                        get("/rooms/1/review")
                                .param("sessionId", sessionId.toString())
                                .secure(true))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("id=\"export-full-note\" disabled")))
                .andExpect(content().string(containsString("id=\"export-section-S\" disabled")))
                .andExpect(content().string(containsString("id=\"export-section-O\" disabled")))
                .andExpect(content().string(containsString("id=\"export-section-A\" disabled")))
                .andExpect(content().string(containsString("id=\"export-section-P\" disabled")));
    }

    @Test
    void shouldEnableDualAndSectionExportAfterApproval() throws Exception {
        UUID sessionId = prepareSession(true);

        mockMvc.perform(
                        get("/rooms/1/review")
                                .param("sessionId", sessionId.toString())
                                .secure(true))
                .andExpect(status().isOk())
                .andExpect(
                        content().string(not(containsString("id=\"export-full-note\" disabled"))))
                .andExpect(
                        content().string(not(containsString("id=\"export-section-S\" disabled"))))
                .andExpect(content().string(containsString("VetExport.exportFull")))
                .andExpect(content().string(containsString("VetExport.copySection")));
    }

    private UUID prepareSession(boolean approved) {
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
                        approved ? RecordingState.APPROVED : RecordingState.ENDED,
                        null,
                        Instant.now(),
                        null,
                        approved));
        SoapDraft draft =
                new SoapDraft(
                        UUID.randomUUID(),
                        sessionId,
                        "edited S",
                        "edited O",
                        "edited A",
                        "edited P",
                        approved,
                        approved ? Instant.now() : null,
                        0,
                        Instant.now());
        if (approved) {
            snapshots.save(new ApprovedExportSnapshot(sessionId, draft, List.of(), List.of()));
        }
        return sessionId;
    }
}
