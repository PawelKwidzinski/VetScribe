package com.vetassistant.web;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class RoomDashboardRenderingTest {
    @Autowired private MockMvc mockMvc;

    @Test
    void shouldRenderZeroAuthDashboardAndThreeScreenRoomRoutes() throws Exception {
        mockMvc.perform(get("/").secure(true))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Gabinet 1")))
                .andExpect(content().string(containsString("Gabinet 2")))
                .andExpect(content().string(containsString("Gabinet 3")))
                .andExpect(content().string(containsString("rooms-collapse-toggle")));
        mockMvc.perform(get("/rooms").secure(true))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("/rooms/1")));
        mockMvc.perform(get("/rooms/1").secure(true))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("screen-consent")))
                .andExpect(content().string(containsString("screen-recording")))
                .andExpect(content().string(containsString("screen-review")))
                .andExpect(content().string(containsString("Art. 13")));
        mockMvc.perform(get("/api/rooms").secure(true))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rooms.length()").value(3));
    }
}
