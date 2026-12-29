package com.vetassistant.web;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vetassistant.notegeneration.ClinicianNoteNoTranscriptException;
import com.vetassistant.notegeneration.SoapApprovedLockedException;
import com.vetassistant.notegeneration.SoapRegenerationService;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class SoapRegenerationControllerTest {
    @Test
    void shouldReturnConflictCodeForClinicianOnlyWithoutTranscript() throws Exception {
        SoapRegenerationService service = Mockito.mock(SoapRegenerationService.class);
        UUID id = UUID.randomUUID();
        when(service.regenerate(id))
                .thenThrow(new ClinicianNoteNoTranscriptException("CLINICIAN_NOTE_NO_TRANSCRIPT"));
        MockMvc mvc =
                MockMvcBuilders.standaloneSetup(new SoapRegenerationController(service)).build();

        mvc.perform(post("/api/sessions/{id}/soap/regenerate", id))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CLINICIAN_NOTE_NO_TRANSCRIPT"));
    }

    @Test
    void shouldReturnForbiddenCodeForApprovedDraft() throws Exception {
        SoapRegenerationService service = Mockito.mock(SoapRegenerationService.class);
        UUID id = UUID.randomUUID();
        when(service.regenerate(id))
                .thenThrow(new SoapApprovedLockedException("SOAP_APPROVED_LOCKED"));
        MockMvc mvc =
                MockMvcBuilders.standaloneSetup(new SoapRegenerationController(service)).build();

        mvc.perform(post("/api/sessions/{id}/soap/regenerate", id))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("SOAP_APPROVED_LOCKED"));
    }
}
