package com.vetassistant.dictionary;

import java.io.IOException;
import java.nio.file.Path;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Loads the static diagnosis catalog during application startup. */
@Configuration(proxyBeanMethods = false)
public class DictionaryConfiguration {
    @Bean
    DiagnosisCatalog diagnosisCatalog(
            @Value("${SRW_CATALOG_PATH:assets/srw-vet-pl.csv}") String catalogPath)
            throws IOException {
        return new DiagnosisCatalogLoader().load(Path.of(catalogPath));
    }
}
