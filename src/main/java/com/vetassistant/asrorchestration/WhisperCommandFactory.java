package com.vetassistant.asrorchestration;

import com.vetassistant.config.tls.VetAssistantProperties;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Builds the whisper-server launch command from externalized inference settings. */
public final class WhisperCommandFactory {
    public List<String> command(
            VetAssistantProperties.Whisper properties, LexiconRepository lexicons) {
        Objects.requireNonNull(properties, "properties");
        Objects.requireNonNull(lexicons, "lexicons");
        List<String> command =
                new ArrayList<>(
                        List.of(
                                "whisper-server",
                                "-m",
                                properties.getModelPath(),
                                "-t",
                                Integer.toString(properties.getThreads()),
                                "-l",
                                properties.getLanguage()));
        switch (properties.getComputePlacement()) {
            case CPU -> command.add("--no-gpu");
            case CUDA, VULKAN -> command.addAll(List.of("-dev", properties.getDevice()));
        }
        if (properties.isNoFallback()) {
            command.add("--no-fallback");
        }
        command.addAll(
                List.of(
                        "--prompt",
                        String.join(", ", lexicons.whisperPrompts()),
                        "--no-speech-thold",
                        "0.6",
                        "--logprob-thold",
                        "-1.0"));
        return List.copyOf(command);
    }
}
