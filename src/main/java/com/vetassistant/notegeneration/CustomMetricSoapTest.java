package com.vetassistant.notegeneration;

import static org.assertj.core.api.Assertions.assertThat;

import com.vetassistant.asrorchestration.AsrTranscriptStore;
import com.vetassistant.config.tls.HardwareProfile;
import com.vetassistant.metrics.ClinicalMetric;
import com.vetassistant.metrics.MetricRepository;
import com.vetassistant.metrics.MetricSource;
import com.vetassistant.metrics.MetricStatus;
import com.vetassistant.session.rooms.ConsentState;
import com.vetassistant.session.rooms.RecordingState;
import com.vetassistant.session.rooms.Session;
import com.vetassistant.session.rooms.SessionRepository;
import com.vetassistant.session.rooms.Species;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class CustomMetricSoapTest {
    @Test
    void shouldIncludeCustomMetricInSoapObjectiveWithoutDuplicateUnit() {
        UUID sessionId = UUID.randomUUID();
        SessionRepository sessions = new SessionRepository();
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
        AsrTranscriptStore transcripts = new AsrTranscriptStore();
        transcripts.add(sessionId, 1, 0, 100, "Puls 14,2");
        MetricRepository metrics = new MetricRepository();
        metrics.save(
                new ClinicalMetric(
                        UUID.randomUUID(),
                        sessionId,
                        "SpO₂",
                        null,
                        "98%",
                        null,
                        "%",
                        MetricStatus.VALID,
                        false,
                        false,
                        null,
                        MetricSource.CUSTOM,
                        false,
                        true,
                        "custom parameter"));
        SoapSynthesisService service =
                new SoapSynthesisService(
                        sessions,
                        transcripts,
                        new SoapDraftRepository(),
                        prompt -> "{\"S\":\"\",\"O\":\"Puls 14,2\",\"A\":\"\",\"P\":\"\"}",
                        new SynthesisCoordinator(
                                HardwareProfile.RTX_HYBRID, new SoloVulkanSwapGate()),
                        metrics);

        SoapDraft draft = service.synthesize(sessionId);

        assertThat(draft.sectionO()).contains("SpO₂: 98%");
        assertThat(draft.sectionO()).doesNotContain("98% %");
    }
}
