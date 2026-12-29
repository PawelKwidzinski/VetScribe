package com.vetassistant.metrics;

import static org.assertj.core.api.Assertions.assertThat;

import com.vetassistant.asrorchestration.LexiconRepository;
import com.vetassistant.asrorchestration.TranscriptSegment;
import com.vetassistant.session.rooms.SpeakerRole;
import com.vetassistant.session.rooms.Species;
import java.io.IOException;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class FailSafeMetricServiceTest {
    private MetricExtractionService extraction;
    private MetricRepository repository;
    private FailSafeMetricService service;

    @BeforeEach
    void setUp() throws IOException {
        extraction = new MetricExtractionService(new LexiconRepository());
        repository = new MetricRepository();
        service = new FailSafeMetricService(extraction, repository);
    }

    @Test
    void shouldRenderAmbiguousValuesAsEmpty() {
        List<ClinicalMetric> metrics =
                service.extractAndStore(
                        UUID.randomUUID(),
                        Species.Dog,
                        segments("Temperatura 38,6 °C", "Temperatura 41,0 °C"));

        ClinicalMetric temperature = byName(metrics).get("rectalTemp");
        assertThat(temperature.valueText()).isEqualTo("--");
        assertThat(temperature.status()).isEqualTo(MetricStatus.MISSING);
        assertThat(temperature.numericValue()).isNull();
    }

    @Test
    void shouldRenderOutOfAbsoluteBoundValuesAsImpossible() {
        List<ClinicalMetric> metrics =
                service.extractAndStore(
                        UUID.randomUUID(), Species.Dog, segments("Temperatura 99,0 °C"));

        ClinicalMetric temperature = byName(metrics).get("rectalTemp");
        assertThat(temperature.valueText()).isEqualTo("--");
        assertThat(temperature.status()).isEqualTo(MetricStatus.IMPOSSIBLE);
        assertThat(temperature.numericValue()).isNull();
    }

    @Test
    void shouldMarkOutOfSpeciesValuesAmber() {
        List<ClinicalMetric> metrics =
                service.extractAndStore(
                        UUID.randomUUID(), Species.Dog, segments("Temperatura 40,0 °C"));

        ClinicalMetric temperature = byName(metrics).get("rectalTemp");
        assertThat(temperature.status()).isEqualTo(MetricStatus.OUT_OF_SPECIES_NORM);
        assertThat(temperature.amberWarning()).isTrue();
        assertThat(temperature.valueText()).isEqualTo("40,0");
    }

    @Test
    void shouldProtectManualEditFromLaterAsrAndPurgeOnSessionLifecycle() {
        UUID sessionId = UUID.randomUUID();
        service.extractAndStore(sessionId, Species.Dog, segments("Temperatura 38,6 °C"));
        ClinicalMetric original = byName(repository.findBySessionId(sessionId)).get("rectalTemp");

        ClinicalMetric edited = service.correctMetric(sessionId, original.metricId(), "39,1");
        assertThat(edited.manuallyEdited()).isTrue();
        assertThat(edited.editMark()).isEqualTo("✎");
        assertThat(edited.source()).isEqualTo(MetricSource.MANUAL);
        assertThat(edited.valueText()).isEqualTo("39,1");

        service.extractAndStore(sessionId, Species.Dog, segments("Temperatura 38,6 °C"));
        assertThat(byName(repository.findBySessionId(sessionId)).get("rectalTemp").valueText())
                .isEqualTo("39,1");

        repository.clearSession(sessionId);
        assertThat(repository.findBySessionId(sessionId)).isEmpty();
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
                .collect(
                        java.util.stream.Collectors.toMap(
                                ClinicalMetric::canonicalName,
                                java.util.function.Function.identity()));
    }
}
