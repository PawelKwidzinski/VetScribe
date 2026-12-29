package com.vetassistant.metrics;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class MetricNoteRendererTest {
    @Test
    void shouldRenderEditedAndCustomMetricsOneToOne() {
        UUID sessionId = UUID.randomUUID();
        ClinicalMetric edited =
                new ClinicalMetric(
                        UUID.randomUUID(),
                        sessionId,
                        "rectalTemp",
                        1,
                        "39,1",
                        new BigDecimal("39.1"),
                        "°C",
                        MetricStatus.VALID,
                        false,
                        true,
                        "✎",
                        MetricSource.MANUAL,
                        true,
                        false,
                        "37,5–39,5 °C");
        ClinicalMetric custom =
                new ClinicalMetric(
                        UUID.randomUUID(),
                        sessionId,
                        "SpO₂",
                        null,
                        "98%",
                        new BigDecimal("98"),
                        "%",
                        MetricStatus.VALID,
                        false,
                        false,
                        null,
                        MetricSource.CUSTOM,
                        false,
                        true,
                        "custom");

        String rendered = MetricNoteRenderer.render(List.of(edited, custom));

        assertThat(rendered).contains("rectalTemp: 39,1 °C", "SpO₂: 98%");
        assertThat(rendered).doesNotContain("98% %");
    }
}
