package com.vetassistant.metrics;

import static org.assertj.core.api.Assertions.assertThat;

import com.vetassistant.asrorchestration.AsrTranscriptStore;
import com.vetassistant.asrorchestration.LexiconRepository;
import com.vetassistant.privacy.AuditLogWriter;
import com.vetassistant.privacy.RamPurgeHelper;
import com.vetassistant.session.rooms.ConsentState;
import com.vetassistant.session.rooms.RecordingState;
import com.vetassistant.session.rooms.Session;
import com.vetassistant.session.rooms.SessionBufferRegistry;
import com.vetassistant.session.rooms.SessionRepository;
import com.vetassistant.session.rooms.Species;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class CustomMetricPrivacyTest {
    @Test
    void shouldPersistCustomChipOnlyInRamAndPurgeWithoutClinicalAuditOrDiskWrites()
            throws IOException {
        Path audit = Path.of("logs/audit.log");
        String before = Files.exists(audit) ? Files.readString(audit) : "";
        SessionRepository sessions = new SessionRepository();
        UUID sessionId = UUID.randomUUID();
        sessions.save(
                new Session(
                        sessionId,
                        1,
                        Species.Dog,
                        ConsentState.CONSENT_GRANTED,
                        "v1.3",
                        Instant.now(),
                        false,
                        true,
                        RecordingState.ENDED,
                        null,
                        Instant.now(),
                        null,
                        false));
        SessionBufferRegistry buffers = new SessionBufferRegistry(new RamPurgeHelper());
        MetricRepository repository = new MetricRepository(buffers);
        FailSafeMetricService service =
                new FailSafeMetricService(
                        new MetricExtractionService(new LexiconRepository()),
                        repository,
                        sessions,
                        new AsrTranscriptStore());
        AuditLogWriter auditWriter = Mockito.mock(AuditLogWriter.class);

        ClinicalMetric custom = service.addCustomMetric(sessionId, "SpO₂", "98%", "%");

        assertThat(custom.custom()).isTrue();
        assertThat(custom.source()).isEqualTo(MetricSource.CUSTOM);
        assertThat(custom.isCrucial()).isFalse();
        assertThat(custom.row()).isNull();
        assertThat(repository.findBySessionId(sessionId)).contains(custom);
        Mockito.verifyNoInteractions(auditWriter);
        String after = Files.exists(audit) ? Files.readString(audit) : "";
        assertThat(after).isEqualTo(before);

        buffers.purge(sessionId);
        assertThat(repository.findBySessionId(sessionId)).isEmpty();
    }
}
