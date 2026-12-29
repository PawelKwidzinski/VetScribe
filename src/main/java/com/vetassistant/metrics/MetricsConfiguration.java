package com.vetassistant.metrics;

import com.vetassistant.asrorchestration.AsrTranscriptStore;
import com.vetassistant.asrorchestration.LexiconRepository;
import com.vetassistant.session.rooms.SessionBufferRegistry;
import com.vetassistant.session.rooms.SessionRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Registers volatile metric extraction, storage, and correction services. */
@Configuration(proxyBeanMethods = false)
public class MetricsConfiguration {
    @Bean
    MetricRepository metricRepository(SessionBufferRegistry bufferRegistry) {
        return new MetricRepository(bufferRegistry);
    }

    @Bean
    MetricExtractionService metricExtractionService(LexiconRepository lexicons) {
        return new MetricExtractionService(lexicons);
    }

    @Bean
    FailSafeMetricService failSafeMetricService(
            MetricExtractionService extractionService,
            MetricRepository repository,
            SessionRepository sessionRepository,
            AsrTranscriptStore transcriptStore) {
        return new FailSafeMetricService(
                extractionService, repository, sessionRepository, transcriptStore);
    }
}
