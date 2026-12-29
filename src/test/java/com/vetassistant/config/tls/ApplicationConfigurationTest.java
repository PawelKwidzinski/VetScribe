package com.vetassistant.config.tls;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.core.env.PropertySource;
import org.springframework.core.io.FileSystemResource;

class ApplicationConfigurationTest {
    private PropertySource<?> configuration;

    @BeforeEach
    void loadApplicationYaml() throws IOException {
        configuration =
                new YamlPropertySourceLoader()
                        .load(
                                "application.yml",
                                new FileSystemResource("src/main/resources/application.yml"))
                        .getFirst();
    }

    @Test
    void shouldImportOptionalDotenvFile() {
        // AC-1/AC-2: .env values can supplement application.yml without requiring the file.
        assertThat(configuration.getProperty("spring.config.import"))
                .isEqualTo("optional:file:.env[.properties]");
    }

    @Test
    void shouldExternalizeWhisperSettings() {
        // AC-1: every whisper.cpp setting has an environment-variable default.
        assertProperty(
                "vetassistant.whisper.model-path",
                "${WHISPER_MODEL_PATH:/app/models/ggml-large-v3-turbo.bin}");
        assertProperty("vetassistant.whisper.model-alias", "${WHISPER_MODEL_ALIAS:large-v3-turbo}");
        assertProperty(
                "vetassistant.whisper.model-variant",
                "${WHISPER_MODEL_VARIANT:ggml-large-v3-turbo}");
        assertProperty("vetassistant.whisper.threads", "${WHISPER_THREADS:4}");
        assertProperty(
                "vetassistant.whisper.compute-placement", "${WHISPER_COMPUTE_PLACEMENT:Vulkan}");
        assertProperty("vetassistant.whisper.timeout", "${WHISPER_TIMEOUT_SECONDS:60}s");
        assertProperty("vetassistant.whisper.no-fallback", "${WHISPER_NO_FALLBACK:true}");
    }

    @Test
    void shouldExternalizeBielikSettings() {
        // AC-2: every Bielik GGUF and inference setting is externalized.
        assertProperty(
                "vetassistant.bielik.model-path",
                "${BIELIK_MODEL_PATH:/app/models/Bielik-11B-v3.2-Instruct.Q4_K_M.gguf}");
        assertProperty("vetassistant.bielik.model-alias", "${BIELIK_MODEL_ALIAS:bielik-11b}");
        assertProperty("vetassistant.bielik.quantization", "${BIELIK_QUANTIZATION:Q4_K_M}");
        assertProperty("vetassistant.bielik.ctx-size", "${BIELIK_CTX_SIZE:4096}");
        assertProperty("vetassistant.bielik.parallel", "${BIELIK_PARALLEL:2}");
        assertProperty("vetassistant.bielik.n-gpu-layers", "${BIELIK_N_GPU_LAYERS:12}");
        assertProperty("vetassistant.bielik.load-mode", "${BIELIK_LOAD_MODE:no-mlock}");
        assertProperty("vetassistant.bielik.kv-cache-type", "${BIELIK_KV_CACHE_TYPE:FP32}");
        assertProperty("vetassistant.bielik.temperature", "${BIELIK_TEMPERATURE:0.2}");
        assertProperty("vetassistant.bielik.max-tokens", "${BIELIK_MAX_TOKENS:1024}");
        assertProperty("vetassistant.bielik.json-grammar", "${BIELIK_JSON_GRAMMAR:true}");
    }

    private void assertProperty(String key, String expected) {
        assertThat(configuration.getProperty(key)).as(key).isEqualTo(expected);
    }
}
