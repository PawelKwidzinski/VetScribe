package com.vetassistant.consent;

import com.vetassistant.privacy.AuditLogWriter;
import com.vetassistant.session.rooms.SessionBufferRegistry;
import com.vetassistant.session.rooms.SessionRepository;
import com.vetassistant.session.rooms.WebSocketSessionRegistry;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Registers consent application services. */
@Configuration(proxyBeanMethods = false)
public class ConsentConfiguration {
    @Bean
    ClinicianNoteService clinicianNoteService(
            SessionRepository repository, AuditLogWriter auditLogWriter) {
        return new ClinicianNoteService(repository, auditLogWriter);
    }

    @Bean
    ConsentService consentService(
            SessionRepository repository,
            AuditLogWriter auditLogWriter,
            SessionBufferRegistry bufferRegistry,
            WebSocketSessionRegistry webSocketRegistry) {
        return new ConsentService(repository, auditLogWriter, bufferRegistry, webSocketRegistry);
    }
}
