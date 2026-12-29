package com.vetassistant.metrics;

import static org.assertj.core.api.Assertions.assertThat;

import com.vetassistant.asrorchestration.LexiconRepository;
import com.vetassistant.asrorchestration.TranscriptSegment;
import com.vetassistant.session.rooms.SpeakerRole;
import com.vetassistant.session.rooms.Species;
import java.io.IOException;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class Row2MetricExtractionTest {
    private MetricExtractionService service;

    @BeforeEach
    void setUp() throws IOException {
        service = new MetricExtractionService(new LexiconRepository());
    }

    @Test
    void shouldExtractEveryRowTwoChipAndExcludeSpo2FromCrucialSet() {
        List<ClinicalMetric> metrics =
                service.extract(
                        UUID.randomUUID(),
                        Species.Dog,
                        segments(
                                "CRT 1,5 s",
                                "Śluzówki różowe, wilgotne",
                                "Odwodnienie 5%",
                                "BCS 4/9",
                                "MCS 3/9",
                                "Ciśnienie 120/80 mmHg",
                                "Węzły chłonne niepowiększone",
                                "Szmer skurczowy III/VI",
                                "Szmer pęcherzykowy prawidłowy",
                                "Brzuch miękki, niebolesny",
                                "Zęby czyste",
                                "Skóra czysta",
                                "SpO2 98%"));
        var byName = byName(metrics);

        assertThat(byName)
                .containsKeys(
                        "crt",
                        "mucousMembranes",
                        "dehydration",
                        "bcs",
                        "mcs",
                        "systolicBP",
                        "lymphNodes",
                        "heartAuscultation",
                        "murmurGrade",
                        "lungAuscultation",
                        "abdomen",
                        "headAndOralCavity",
                        "skinAndCoat");
        assertThat(byName.get("crt").valueText()).isEqualTo("1,5");
        assertThat(byName.get("dehydration").numericValue()).isEqualByComparingTo("5");
        assertThat(byName.get("bcs").numericValue()).isEqualByComparingTo("4");
        assertThat(byName.get("mcs").numericValue()).isEqualByComparingTo("3");
        assertThat(byName.get("systolicBP").row()).isEqualTo(2);
        assertThat(byName.get("murmurGrade").valueText()).isEqualTo("III/VI");
        assertThat(byName.get("mucousMembranes").valueText()).contains("różowe");
        assertThat(byName.get("lymphNodes").valueText()).contains("niepowiększone");
        assertThat(byName.get("heartAuscultation").valueText()).contains("III/VI");
        assertThat(byName.get("lungAuscultation").valueText()).contains("prawidłowy");
        assertThat(byName.get("abdomen").valueText()).contains("miękki");
        assertThat(byName.get("headAndOralCavity").valueText()).contains("czyste");
        assertThat(byName.get("skinAndCoat").valueText()).contains("czysta");
        assertThat(metrics)
                .noneMatch(metric -> metric.canonicalName().toLowerCase().contains("spo"));
        assertThat(metrics).allSatisfy(metric -> assertThat(metric.isCrucial()).isTrue());
    }

    @Test
    void shouldKeepRowTwoVisibleWhenValuesAreMissing() {
        List<ClinicalMetric> metrics = service.extract(UUID.randomUUID(), Species.Other, List.of());

        assertThat(metrics)
                .anySatisfy(metric -> {
                    assertThat(metric.row()).isEqualTo(2);
                    assertThat(metric.valueText()).isEqualTo("--");
                });
        assertThat(metrics).filteredOn(metric -> metric.row() == 2).hasSize(13);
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
