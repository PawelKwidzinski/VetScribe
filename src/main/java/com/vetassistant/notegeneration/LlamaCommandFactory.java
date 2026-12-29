package com.vetassistant.notegeneration;

import com.vetassistant.config.tls.VetAssistantProperties;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/** Builds llama-server launch arguments from the external Bielik configuration. */
public final class LlamaCommandFactory {
    public List<String> command(VetAssistantProperties.Bielik properties) {
        Objects.requireNonNull(properties, "properties");
        List<String> command =
                new ArrayList<>(
                        List.of(
                                "llama-server",
                                "-m",
                                properties.getModelPath(),
                                "--alias",
                                properties.getModelAlias(),
                                "--ctx-size",
                                Integer.toString(properties.getCtxSize()),
                                "--parallel",
                                Integer.toString(properties.getParallel()),
                                "--n-gpu-layers",
                                Integer.toString(properties.getNGpuLayers()),
                                "--load-mode",
                                loadMode(properties.getLoadMode()),
                                "--cache-type-k",
                                cacheType(properties.getKvCacheType()),
                                "--cache-type-v",
                                cacheType(properties.getKvCacheType()),
                                "--temp",
                                Double.toString(properties.getTemperature()),
                                "--n-predict",
                                Integer.toString(properties.getMaxTokens())));
        if (properties.isJsonGrammar()) {
            command.addAll(List.of("--json-schema", "{\"type\":\"object\"}"));
        }
        return List.copyOf(command);
    }

    private String loadMode(String configured) {
        return "no-mlock".equals(configured) ? "mmap" : configured;
    }

    private String cacheType(String configured) {
        return switch (configured.toUpperCase(Locale.ROOT)) {
            case "FP32" -> "f32";
            case "FP16" -> "f16";
            default -> configured.toLowerCase(Locale.ROOT);
        };
    }
}
