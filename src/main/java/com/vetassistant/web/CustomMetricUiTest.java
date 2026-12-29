package com.vetassistant.web;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class CustomMetricUiTest {
    @Test
    void shouldProvideCustomChipFormAndApiWiring() throws Exception {
        String template = Files.readString(Path.of("src/main/jte/rooms/review.jte"));
        String javascript = Files.readString(Path.of("src/main/resources/static/js/metrics.js"));

        assertThat(template).contains("Custom parameter", "VetMetrics.addCustom", "SpO₂");
        assertThat(javascript).contains("/metrics/custom", "canonicalName", "valueText", "unit");
    }
}
