package com.vetassistant.asrorchestration;

import java.io.IOException;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Registers the read-only lexicon repository at application startup. */
@Configuration(proxyBeanMethods = false)
public class LexiconConfiguration {
    @Bean
    LexiconRepository lexiconRepository() throws IOException {
        return new LexiconRepository();
    }
}
