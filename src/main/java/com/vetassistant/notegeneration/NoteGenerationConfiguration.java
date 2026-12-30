package com.vetassistant.notegeneration;

import com.vetassistant.asrorchestration.AsrRecordingConsumer;
import com.vetassistant.asrorchestration.AsrTranscriptStore;
import com.vetassistant.asrorchestration.IncrementalAsrService;
import com.vetassistant.config.tls.HardwareProfile;
import com.vetassistant.config.tls.VetAssistantProperties;
import com.vetassistant.dictionary.DiagnosisCodeRepository;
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
    ApprovedExportSnapshotRepository approvedExportSnapshotRepository() {
        return new ApprovedExportSnapshotRepository();
    }

    @Bean
    SoapApprovalService soapApprovalService(
            SessionRepository sessionRepository,
            SoapDraftRepository draftRepository,
            MetricRepository metricRepository,
            DiagnosisCodeRepository diagnosisCodeRepository,
            ApprovedExportSnapshotRepository snapshotRepository,
            SessionBufferRegistry bufferRegistry,
            AuditLogWriter auditLogWriter) {
        return new SoapApprovalService(
                sessionRepository,
                draftRepository,
                metricRepository,
                diagnosisCodeRepository,
                snapshotRepository,
                bufferRegistry,
                auditLogWriter);
    }

    @Bean
    ApprovedExportService approvedExportService(
            SessionRepository sessionRepository,
            ApprovedExportSnapshotRepository snapshotRepository) {
        return new ApprovedExportService(sessionRepository, snapshotRepository);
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
            FailSafeMetricService metricService,
            AsrRecordingConsumer recordingConsumer) {
        return new RecordingEndOrchestrator(
                sessionRepository,
                asrService,
                synthesisService,
                transcriptStore,
                draftRepository,
                webSocketRegistry,
                auditLogWriter,
                metricService,
                recordingConsumer);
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
