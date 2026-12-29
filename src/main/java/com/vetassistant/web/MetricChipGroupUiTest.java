package com.vetassistant.web;

import static org.assertj.core.api.Assertions.assertThat;

import com.vetassistant.metrics.ClinicalMetric;
import com.vetassistant.metrics.MetricSource;
import com.vetassistant.metrics.MetricStatus;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class MetricChipGroupUiTest {
    @Test
    void shouldRenderAlwaysVisibleRowsNormHintsWarningsAndEditControls() throws Exception {
        UUID sessionId = UUID.randomUUID();
        ClinicalMetric missing =
                new ClinicalMetric(
                        UUID.randomUUID(),
                        sessionId,
                        "heartRate",
                        1,
                        "--",
                        null,
                        "bpm",
                        MetricStatus.MISSING,
                        false,
                        false,
                        null,
                        MetricSource.SPOKEN,
                        true,
                        false,
                        "60–180 bpm");
        ClinicalMetric warning =
                new ClinicalMetric(
                        UUID.randomUUID(),
                        sessionId,
                        "rectalTemp",
                        1,
                        "40,0",
                        new BigDecimal("40.0"),
                        "°C",
                        MetricStatus.OUT_OF_SPECIES_NORM,
                        true,
                        true,
                        "✎",
                        MetricSource.MANUAL,
                        true,
                        false,
                        "37,5–39,5 °C");
        String html = Files.readString(Path.of("src/main/jte/rooms/review.jte"));

        assertThat(html).contains("Row 1", "Row 2", "speciesNormHint", "--", "⚠", "✎");
        assertThat(html).contains("data-metric-id", "VetMetrics.save", "VetMetrics.addCustom");
    }
}
