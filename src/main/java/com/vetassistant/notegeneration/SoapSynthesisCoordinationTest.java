package com.vetassistant.notegeneration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.vetassistant.asrorchestration.AsrTranscriptStore;
import com.vetassistant.config.tls.HardwareProfile;
import com.vetassistant.session.rooms.ConsentState;
import com.vetassistant.session.rooms.RecordingState;
import com.vetassistant.session.rooms.Session;
import com.vetassistant.session.rooms.SessionRepository;
import com.vetassistant.session.rooms.Species;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class SoapSynthesisCoordinationTest {
    @Test
    void shouldReleaseSoloVulkanLeaseWhenSynthesisFails() {
        SoloVulkanSwapGate gate = new SoloVulkanSwapGate();
        SynthesisCoordinator coordinator =
                new SynthesisCoordinator(HardwareProfile.SOLO_VULKAN, gate);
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
        SoapSynthesisService service =
                new SoapSynthesisService(
                        sessions,
                        new AsrTranscriptStore(),
                        new SoapDraftRepository(),
                        prompt -> {
                            throw new IllegalStateException("sidecar failure");
                        },
                        coordinator);

        assertThatThrownBy(() -> service.synthesize(sessionId))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gate.isHeavyEngineResident()).isFalse();
    }
}
