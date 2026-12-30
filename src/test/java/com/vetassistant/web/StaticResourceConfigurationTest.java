package com.vetassistant.web;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class StaticResourceConfigurationTest {
    @Autowired private MockMvc mockMvc;

    @Test
    void shouldServeCompiledStylesheetAndFrontendScripts() throws Exception {
        mockMvc.perform(get("/static/css/app.css").secure(true))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("species-tile")));
        mockMvc.perform(get("/static/js/theme.js").secure(true))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("VetTheme")));
    }
}
