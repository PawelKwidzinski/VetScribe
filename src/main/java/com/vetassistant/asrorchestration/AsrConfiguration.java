package com.vetassistant.asrorchestration;

import com.vetassistant.config.tls.VetAssistantProperties;
import com.vetassistant.session.rooms.RoomAudioRingBufferRegistry;
import com.vetassistant.session.rooms.SessionBufferRegistry;
import com.vetassistant.session.rooms.TranscriptRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

/** Registers the volatile VAD pipeline and its explicit fallback selection. */
@Configuration(proxyBeanMethods = false)
public class AsrConfiguration {
    @Bean
    VadProbabilitySourceProvider vadProbabilitySourceProvider(VetAssistantProperties properties) {
        return new VadProbabilitySourceProvider(
                properties.getVad().getModelPath(), properties.getVad().isSpectralFallback());
    }

    @Bean
    VadProbabilitySource vadProbabilitySource(VadProbabilitySourceProvider provider) {
        return provider.get();
    }

    @Bean
    SileroVadSegmenter sileroVadSegmenter(VadProbabilitySource probabilitySource) {
        return new SileroVadSegmenter(probabilitySource);
    }

    @Bean
    PerRoomVadPipeline perRoomVadPipeline(
            RoomAudioRingBufferRegistry rooms,
            SileroVadSegmenter segmenter,
            SessionBufferRegistry bufferRegistry,
            VadProbabilitySourceProvider streamingProbabilitySources) {
        return new PerRoomVadPipeline(
                rooms, segmenter, bufferRegistry, streamingProbabilitySources);
    }

    @Bean
    WhisperSidecar whisperSidecar(VetAssistantProperties properties, LexiconRepository lexicons) {
        return new WhisperCppSidecar(RestClient.builder(), properties.getWhisper(), lexicons);
    }

    @Bean
    AsrTranscriptStore asrTranscriptStore(SessionBufferRegistry bufferRegistry) {
        return new AsrTranscriptStore(bufferRegistry);
    }

    @Bean
    AsrConcurrencyLimiter asrConcurrencyLimiter() {
        return new AsrConcurrencyLimiter();
    }

    @Bean
    AsrRecordingConsumer asrRecordingConsumer(
            PerRoomVadPipeline vadPipeline,
            IncrementalAsrService asrService,
            SessionBufferRegistry bufferRegistry) {
        return new AsrRecordingConsumer(vadPipeline, asrService, bufferRegistry);
    }

    @Bean
    IncrementalAsrService incrementalAsrService(
            PerRoomVadPipeline vadPipeline,
            WhisperSidecar whisperSidecar,
            AsrTranscriptStore transcriptStore,
            TranscriptRepository compatibilityRepository,
            LexiconRepository lexicons,
            AsrConcurrencyLimiter limiter) {
        return new IncrementalAsrService(
                vadPipeline,
                whisperSidecar,
                transcriptStore,
                compatibilityRepository,
                lexicons,
                limiter);
    }
}
