package com.vetassistant.consent;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class ConsentClauseControllerTest {
    @Autowired private MockMvc mockMvc;

    @Test
    void shouldReturnVersionedClauseContract() throws Exception {
        // AC-2: GET /api/consent/clause returns v1.3, text and all required citations.
        mockMvc.perform(get("/api/consent/clause").secure(true))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.version").value("v1.3"))
                .andExpect(jsonPath("$.text").isNotEmpty())
                .andExpect(jsonPath("$.citations.length()").value(3))
                .andExpect(jsonPath("$.citations[0]").value("GDPR/RODO Art. 13"))
                .andExpect(jsonPath("$.citations[1]").value("GDPR/RODO Art. 9(2)(h)"))
                .andExpect(jsonPath("$.citations[2]").value("GDPR/RODO Art. 7§3"));
    }

    @Test
    void shouldRenderScreenOneWithConsentGate() throws Exception {
        // AC-1/AC-3: Screen 1 shows the clause and disables Start while unchecked.
        mockMvc.perform(get("/rooms/1").secure(true).accept(MediaType.TEXT_HTML))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Art. 13")))
                .andExpect(content().string(containsString("Art. 9(2)(h)")))
                .andExpect(content().string(containsString("Art. 7§3")))
                .andExpect(content().string(containsString("type=\"checkbox\"")))
                .andExpect(content().string(containsString("id=\"start-recording\"")))
                .andExpect(content().string(containsString("disabled")));
    }
}
