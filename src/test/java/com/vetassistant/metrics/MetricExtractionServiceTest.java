package com.vetassistant.metrics;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import com.vetassistant.asrorchestration.LexiconRepository;
import com.vetassistant.asrorchestration.TranscriptSegment;
import com.vetassistant.session.rooms.SpeakerRole;
import com.vetassistant.session.rooms.Species;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class MetricExtractionServiceTest {
    private MetricExtractionService service;

    @BeforeEach
    void setUp() throws IOException {
        service = new MetricExtractionService(new LexiconRepository());
    }

    @Test
    void shouldExtractRowOneMetricsAndConvertGrams() {
        List<ClinicalMetric> metrics =
                service.extract(
                        UUID.randomUUID(),
                        Species.Cat,
                        segments(
                                "Waga 12500 g",
                                "Temperatura 38,6 °C",
                                "Tętno 120 bpm",
                                "Oddechy 24 /min",
                                "Ciśnienie 120/80 mmHg",
                                "Ból 4/10",
                                "BAR"));
        var byName = byName(metrics);

        assertThat(byName.get("weight").valueText()).isEqualTo("12,5");
        assertThat(byName.get("weight").numericValue()).isEqualByComparingTo("12.5");
        assertThat(byName.get("weight").unit()).isEqualTo("kg");
        assertThat(byName.get("rectalTemp").valueText()).isEqualTo("38,6");
        assertThat(byName.get("heartRate").numericValue()).isEqualByComparingTo("120");
        assertThat(byName.get("respirationRate").numericValue()).isEqualByComparingTo("24");
        assertThat(byName.get("systolicBP").row()).isEqualTo(1);
        assertThat(byName.get("systolicBP").numericValue()).isEqualByComparingTo("120");
        assertThat(byName.get("painScore").numericValue()).isEqualByComparingTo("4");
        assertThat(byName.get("behavior").valueText()).contains("BAR");
    }

    @Test
    void shouldConditionNormsAndKeepOtherWideConservative() {
        List<ClinicalMetric> dog =
                service.extract(UUID.randomUUID(), Species.Dog, segments("Temperatura 40,0 °C"));
        List<ClinicalMetric> other =
                service.extract(UUID.randomUUID(), Species.Other, segments("Temperatura 40,0 °C"));

        ClinicalMetric dogTemp = byName(dog).get("rectalTemp");
        ClinicalMetric otherTemp = byName(other).get("rectalTemp");
        assertThat(dogTemp.status()).isEqualTo(MetricStatus.OUT_OF_SPECIES_NORM);
        assertThat(dogTemp.amberWarning()).isTrue();
        assertThat(otherTemp.status()).isEqualTo(MetricStatus.VALID);
        assertThat(otherTemp.speciesNormHint()).contains("wide");
        List<ClinicalMetric> repeated =
                service.extract(UUID.randomUUID(), Species.Dog, segments("Temperatura 40,0 °C"));
        assertThat(repeated)
                .extracting(
                        ClinicalMetric::canonicalName,
                        ClinicalMetric::valueText,
                        ClinicalMetric::status,
                        ClinicalMetric::amberWarning)
                .containsExactlyElementsOf(
                        dog.stream()
                                .map(metric ->
                                        tuple(
                                                metric.canonicalName(),
                                                metric.valueText(),
                                                metric.status(),
                                                metric.amberWarning()))
                                .toList());
    }

    @Test
    void shouldPreserveDecimalSeparatorsAndRenderMissingChips() {
        List<ClinicalMetric> metrics =
                service.extract(
                        UUID.randomUUID(),
                        Species.Dog,
                        segments("Temperatura 38,6 °C", "Waga 14,2 kg"));
        var byName = byName(metrics);

        assertThat(byName.get("rectalTemp").valueText()).isEqualTo("38,6");
        assertThat(byName.get("rectalTemp").numericValue())
                .isEqualByComparingTo(new BigDecimal("38.6"));
        assertThat(byName.get("weight").valueText()).isEqualTo("14,2");
        assertThat(byName.get("weight").numericValue())
                .isEqualByComparingTo(new BigDecimal("14.2"));
        assertThat(byName.get("heartRate").valueText()).isEqualTo("--");
        assertThat(byName.get("heartRate").status()).isEqualTo(MetricStatus.MISSING);
    }

    private static List<TranscriptSegment> segments(String... texts) {
        return java.util.Arrays.stream(texts)
                .map(text ->
                        new TranscriptSegment(
                                UUID.randomUUID(),
                                UUID.randomUUID(),
                                1,
                                0,
                                text,
                                0,
                                100,
                                SpeakerRole.UNKNOWN,
                                true))
                .toList();
    }

    private static java.util.Map<String, ClinicalMetric> byName(List<ClinicalMetric> metrics) {
        return metrics.stream()
                .collect(Collectors.toMap(ClinicalMetric::canonicalName, Function.identity()));
    }
}
