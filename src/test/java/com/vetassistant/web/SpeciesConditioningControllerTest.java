package com.vetassistant.web;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.vetassistant.asrorchestration.LexiconRepository;
import com.vetassistant.session.rooms.Species;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class SpeciesConditioningControllerTest {
    @Autowired private MockMvc mockMvc;
    @Autowired private LexiconRepository lexiconRepository;

    @Test
    void shouldApplySpeciesToVolatileSessionAndConditionNorms() throws Exception {
        // AC-2/AC-3: PUT updates volatile state and Other retains wide review bands.
        String created =
                mockMvc.perform(
                                post("/api/sessions")
                                        .secure(true)
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content("{\"roomId\":1,\"species\":\"Dog\"}"))
                        .andExpect(status().isCreated())
                        .andReturn()
                        .getResponse()
                        .getContentAsString();
        String sessionId = JsonPath.read(created, "$.sessionId");

        mockMvc.perform(
                        put("/api/sessions/{id}/species", sessionId)
                                .secure(true)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"species\":\"Other\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.species").value("Other"));
        mockMvc.perform(get("/api/sessions/{id}", sessionId).secure(true))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.species").value("Other"));
        org.assertj.core.api.Assertions.assertThat(
                        lexiconRepository.speciesNorms(Species.Other).get("wideConservative"))
                .isEqualTo(true);
    }

    @Test
    void shouldRenderPolishSpeciesTilesWithPressedState() throws Exception {
        // AC-1: Screen 1 has Pies/Kot/Inne tiles with aria-pressed state.
        mockMvc.perform(get("/rooms/1").secure(true))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Pies")))
                .andExpect(content().string(containsString("Kot")))
                .andExpect(content().string(containsString("Inne")))
                .andExpect(content().string(containsString("aria-pressed")));
    }

    @Test
    void shouldRejectInvalidSpecies() throws Exception {
        String created =
                mockMvc.perform(
                                post("/api/sessions")
                                        .secure(true)
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content("{\"roomId\":1,\"species\":\"Dog\"}"))
                        .andReturn()
                        .getResponse()
                        .getContentAsString();
        String sessionId = JsonPath.read(created, "$.sessionId");

        mockMvc.perform(
                        put("/api/sessions/{id}/species", sessionId)
                                .secure(true)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"species\":\"Rabbit\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("SPECIES_INVALID"));
    }
}
