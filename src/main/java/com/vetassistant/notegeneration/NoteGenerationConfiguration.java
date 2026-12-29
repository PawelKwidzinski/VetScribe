package com.vetassistant.notegeneration;

import com.vetassistant.asrorchestration.AsrTranscriptStore;
import com.vetassistant.asrorchestration.IncrementalAsrService;
import com.vetassistant.config.tls.HardwareProfile;
import com.vetassistant.config.tls.VetAssistantProperties;
import com.vetassistant.metrics.FailSafeMetricService;
import com.vetassistant.metrics.MetricRepository;
import com.vetassistant.privacy.AuditLogWriter;
import com.vetassistant.session.rooms.SessionBufferRegistry;
import com.vetassistant.session.rooms.SessionRepository;
import com.vetassistant.session.rooms.WebSocketSessionRegistry;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

/** Registers volatile note-generation services. */
@Configuration(proxyBeanMethods = false)
public class NoteGenerationConfiguration {
    @Bean
    SoapDraftRepository soapDraftRepository(SessionBufferRegistry bufferRegistry) {
        return new SoapDraftRepository(bufferRegistry);
    }

    @Bean
    SoapDraftService soapDraftService(
            SessionRepository sessionRepository, SoapDraftRepository draftRepository) {
        return new SoapDraftService(sessionRepository, draftRepository);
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
            SynthesisCoordinator synthesisCoordinator,
            MetricRepository metricRepository) {
        return new SoapSynthesisService(
                sessionRepository,
                transcriptStore,
                draftRepository,
                llamaSidecar,
                synthesisCoordinator,
                metricRepository);
    }

    @Bean
    RecordingEndOrchestrator recordingEndOrchestrator(
            SessionRepository sessionRepository,
            IncrementalAsrService asrService,
            SoapSynthesisService synthesisService,
            AsrTranscriptStore transcriptStore,
            SoapDraftRepository draftRepository,
            WebSocketSessionRegistry webSocketRegistry,
            AuditLogWriter auditLogWriter,
            FailSafeMetricService metricService) {
        return new RecordingEndOrchestrator(
                sessionRepository,
                asrService,
                synthesisService,
                transcriptStore,
                draftRepository,
                webSocketRegistry,
                auditLogWriter,
                metricService);
    }

    @Bean
    SoapRegenerationService soapRegenerationService(
            SessionRepository sessionRepository,
            AsrTranscriptStore transcriptStore,
            SoapDraftRepository draftRepository,
            SoapSynthesisService synthesisService) {
        return new SoapRegenerationService(
                sessionRepository, transcriptStore, draftRepository, synthesisService);
    }
}
