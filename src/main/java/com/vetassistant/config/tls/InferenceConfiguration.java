package com.vetassistant.config.tls;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Registers typed inference properties and validates them during startup. */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(VetAssistantProperties.class)
public class InferenceConfiguration {
    @Bean
    InferencePropertiesValidator inferencePropertiesValidator(VetAssistantProperties properties) {
        InferencePropertiesValidator validator = new InferencePropertiesValidator();
        validator.validate(properties);
        return validator;
    }
}
