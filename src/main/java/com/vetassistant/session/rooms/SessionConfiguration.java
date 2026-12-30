package com.vetassistant.session.rooms;

import com.vetassistant.privacy.AuditLogWriter;
import com.vetassistant.privacy.RamPurgeHelper;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Registers volatile session infrastructure. */
@Configuration(proxyBeanMethods = false)
public class SessionConfiguration {
    @Bean
    SessionRepository sessionRepository() {
        return new SessionRepository();
    }

    @Bean
    SessionService sessionService(
            SessionRepository repository, TabLeaseService leases, RoomContextRegistry contexts) {
        return new SessionService(repository, leases, contexts);
    }

    @Bean
    SessionBufferRegistry sessionBufferRegistry(RamPurgeHelper purgeHelper) {
        return new SessionBufferRegistry(purgeHelper);
    }

    @Bean
    WebSocketSessionRegistry webSocketSessionRegistry() {
        return new WebSocketSessionRegistry();
    }

    @Bean
    TranscriptRepository transcriptRepository(SessionBufferRegistry bufferRegistry) {
        return new TranscriptRepository(bufferRegistry);
    }

    @Bean
    RoomAudioRingBufferRegistry roomAudioRingBufferRegistry() {
        return new RoomAudioRingBufferRegistry();
    }

    @Bean
    RecordingLifecycleService recordingLifecycleService(
            SessionRepository repository,
            RoomAudioRingBufferRegistry rooms,
            SessionBufferRegistry bufferRegistry,
            WebSocketSessionRegistry webSocketRegistry,
            AuditLogWriter auditLogWriter) {
        return new RecordingLifecycleService(
                repository, rooms, bufferRegistry, webSocketRegistry, auditLogWriter);
    }
}
