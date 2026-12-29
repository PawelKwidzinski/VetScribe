package com.vetassistant.privacy;

import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Registers privacy core services without persisting clinical state. */
@Configuration(proxyBeanMethods = false)
public class PrivacyConfiguration {
    @Bean
    RamPurgeHelper ramPurgeHelper() {
        return new RamPurgeHelper();
    }

    @Bean
    AuditLogWriter auditLogWriter() {
        return new AuditLogWriter(LoggerFactory.getLogger(AuditLogWriter.LOGGER_NAME));
    }
}
