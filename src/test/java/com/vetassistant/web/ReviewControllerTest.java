package com.vetassistant.web;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vetassistant.dictionary.DiagnosisCodeRepository;
import com.vetassistant.metrics.ClinicalMetric;
import com.vetassistant.metrics.FailSafeMetricService;
import com.vetassistant.notegeneration.ApprovedExportSnapshotRepository;
import com.vetassistant.notegeneration.SoapDraft;
import com.vetassistant.notegeneration.SoapDraftRepository;
import gg.jte.TemplateEngine;
import gg.jte.output.StringOutput;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class ReviewControllerTest {
    @Test
    void shouldRenderScreenThreeReviewAndMetricGroups() throws Exception {
        UUID sessionId = UUID.randomUUID();
        FailSafeMetricService metrics = Mockito.mock(FailSafeMetricService.class);
        SoapDraftRepository drafts = new SoapDraftRepository();
        drafts.save(
                new SoapDraft(
                        UUID.randomUUID(),
                        sessionId,
                        "S",
                        "O",
                        "A",
                        "P",
                        false,
                        null,
                        0,
                        Instant.now()));
        ClinicalMetric metric =
                new ClinicalMetric(
                        UUID.randomUUID(),
                        sessionId,
                        "rectalTemp",
                        1,
                        "38,6",
                        null,
                        "°C",
                        com.vetassistant.metrics.MetricStatus.VALID,
                        false,
                        false,
                        null,
                        com.vetassistant.metrics.MetricSource.SPOKEN,
                        true,
                        false,
                        "37,5–39,5 °C");
        org.mockito.Mockito.when(metrics.getMetrics(sessionId)).thenReturn(List.of(metric));
        TemplateEngine templateEngine = Mockito.mock(TemplateEngine.class);
        Mockito.doAnswer(
                        invocation -> {
                            StringOutput output = invocation.getArgument(2);
                            output.writeContent("Row 1 Row 2 S O A P");
                            return null;
                        })
                .when(templateEngine)
                .render(
                        Mockito.eq("rooms/review.jte"),
                        Mockito.anyMap(),
                        Mockito.any(StringOutput.class));
        MockMvc mvc =
                MockMvcBuilders.standaloneSetup(
                                new ReviewController(
                                        null,
                                        metrics,
                                        drafts,
                                        new ApprovedExportSnapshotRepository(),
                                        new DiagnosisCodeRepository(),
                                        templateEngine))
                        .build();

        mvc.perform(get("/rooms/1/review").param("sessionId", sessionId.toString()))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Row 1")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Row 2")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("S")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("O")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("A")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("P")));
    }
}
