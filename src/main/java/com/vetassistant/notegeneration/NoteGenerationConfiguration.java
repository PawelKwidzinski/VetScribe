package com.vetassistant.notegeneration;

import com.vetassistant.asrorchestration.AsrTranscriptStore;
import com.vetassistant.config.tls.HardwareProfile;
import com.vetassistant.config.tls.VetAssistantProperties;
import com.vetassistant.session.rooms.SessionRepository;
import com.vetassistant.session.rooms.TranscriptRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

/** Registers volatile note-generation services. */
@Configuration(proxyBeanMethods = false)
public class NoteGenerationConfiguration {
    @Bean
    SoapDraftRepository soapDraftRepository() {
        return new SoapDraftRepository();
    }

    @Bean
    LlamaSidecar llamaSidecar(VetAssistantProperties properties) {
        return new LlamaCppSidecar(RestClient.builder(), properties.getBielik());
    }

    @Bean
    SynthesisCoordinator synthesisCoordinator(VetAssistantProperties properties) {
        return new SynthesisCoordinator(
                HardwareProfile.fromId(properties.getHardware().getProfile()),
                new SoloVulkanSwapGate(),
                properties.getBielik().getParallel());
    }

    @Bean
    SoapSynthesisService soapSynthesisService(
            SessionRepository sessionRepository,
            AsrTranscriptStore transcriptStore,
            SoapDraftRepository draftRepository,
            LlamaSidecar llamaSidecar,
            SynthesisCoordinator synthesisCoordinator) {
        return new SoapSynthesisService(
                sessionRepository,
                transcriptStore,
                draftRepository,
                llamaSidecar,
                synthesisCoordinator);
    }

    @Bean
    SoapRegenerationService soapRegenerationService(
            SessionRepository sessionRepository,
            TranscriptRepository transcriptRepository,
            SoapDraftRepository draftRepository) {
        return new SoapRegenerationService(
                sessionRepository, transcriptRepository, draftRepository);
    }
}
