package com.vetassistant.consent;

import com.vetassistant.privacy.AuditLogWriter;
import com.vetassistant.session.rooms.SessionRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Registers consent application services. */
@Configuration(proxyBeanMethods = false)
public class ConsentConfiguration {
    @Bean
    ConsentService consentService(SessionRepository repository, AuditLogWriter auditLogWriter) {
        return new ConsentService(repository, auditLogWriter);
    }
}
