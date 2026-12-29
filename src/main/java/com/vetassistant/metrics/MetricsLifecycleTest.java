package com.vetassistant.metrics;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.vetassistant.asrorchestration.AsrTranscriptStore;
import com.vetassistant.asrorchestration.LexiconRepository;
import com.vetassistant.asrorchestration.TranscriptSegment;
import com.vetassistant.privacy.RamPurgeHelper;
import com.vetassistant.privacy.RamPurgeResult;
import com.vetassistant.session.rooms.ConsentState;
import com.vetassistant.session.rooms.RecordingState;
import com.vetassistant.session.rooms.Session;
import com.vetassistant.session.rooms.SessionBufferRegistry;
import com.vetassistant.session.rooms.SessionRepository;
import com.vetassistant.session.rooms.SpeakerRole;
import com.vetassistant.session.rooms.Species;
import java.io.IOException;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class MetricsLifecycleTest {
    @Test
    void shouldLockApprovedSessionAndPurgeMetricBuffers() throws IOException {
        SessionRepository sessions = new SessionRepository();
        SessionBufferRegistry buffers = new SessionBufferRegistry(new RamPurgeHelper());
        MetricRepository repository = new MetricRepository(buffers);
        FailSafeMetricService service =
                new FailSafeMetricService(
                        new MetricExtractionService(new LexiconRepository()),
                        repository,
                        sessions,
                        new AsrTranscriptStore());
        UUID approvedId = UUID.randomUUID();
        sessions.save(session(approvedId, true));
        ClinicalMetric metric =
                new ClinicalMetric(
                        UUID.randomUUID(),
                        approvedId,
                        "rectalTemp",
                        1,
                        "38,6",
                        null,
                        "°C",
                        MetricStatus.VALID,
                        false,
                        false,
                        null,
                        MetricSource.SPOKEN,
                        true,
                        false,
                        "37,5–39,5 °C");
        repository.save(metric);

        assertThatThrownBy(() -> service.correctMetric(approvedId, metric.metricId(), "39,1"))
                .isInstanceOf(MetricApprovedLockedException.class);

        UUID activeId = UUID.randomUUID();
        sessions.save(session(activeId, false));
        service.extractAndStore(
                activeId,
                Species.Dog,
                List.of(
                        new TranscriptSegment(
                                UUID.randomUUID(),
                                activeId,
                                1,
                                0,
                                "Temperatura 38,6 °C",
                                0,
                                100,
                                SpeakerRole.UNKNOWN,
                                true)));
        RamPurgeResult purge = buffers.purge(activeId);

        assertThat(repository.findBySessionId(activeId)).isEmpty();
        assertThat(purge.purgeLatencyMs()).isLessThan(1000);
    }

    private Session session(UUID id, boolean approved) {
        return new Session(
                id,
                1,
                Species.Dog,
                ConsentState.CONSENT_GRANTED,
                "v1.3",
                Instant.now(),
                false,
                true,
                approved ? RecordingState.APPROVED : RecordingState.RECORDING,
                null,
                Instant.now(),
                null,
                approved);
    }
}
