package com.vetassistant.notegeneration;

import static org.assertj.core.api.Assertions.assertThat;

import com.vetassistant.config.tls.VetAssistantProperties;
import java.util.List;
import org.junit.jupiter.api.Test;

class LlamaCommandFactoryTest {
    @Test
    void shouldBuildConfigurableBielikServerCommand() {
        VetAssistantProperties properties = new VetAssistantProperties();
        VetAssistantProperties.Bielik bielik = properties.getBielik();
        bielik.setModelPath("/models/bielik.gguf");
        bielik.setModelAlias("bielik-test");
        bielik.setCtxSize(8192);
        bielik.setParallel(3);
        bielik.setNGpuLayers(8);
        bielik.setLoadMode("no-mlock");
        bielik.setKvCacheType("FP16");
        bielik.setTemperature(0.4);
        bielik.setMaxTokens(2048);
        bielik.setJsonGrammar(true);

        List<String> command = new LlamaCommandFactory().command(bielik);

        assertThat(command)
                .contains(
                        "llama-server",
                        "-m",
                        "/models/bielik.gguf",
                        "--alias",
                        "bielik-test",
                        "--ctx-size",
                        "8192",
                        "--parallel",
                        "3",
                        "--n-gpu-layers",
                        "8",
                        "--load-mode",
                        "mmap",
                        "--cache-type-k",
                        "f16",
                        "--cache-type-v",
                        "f16",
                        "--temp",
                        "0.4",
                        "--n-predict",
                        "2048",
                        "--json-schema");
        assertThat(command).contains("{\"type\":\"object\"}");
    }
}
