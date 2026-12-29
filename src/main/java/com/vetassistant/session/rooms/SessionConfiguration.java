package com.vetassistant.session.rooms;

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
    SessionService sessionService(SessionRepository repository) {
        return new SessionService(repository);
    }
}
