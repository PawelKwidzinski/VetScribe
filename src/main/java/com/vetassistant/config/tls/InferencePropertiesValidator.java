package com.vetassistant.config.tls;

import java.util.Objects;
import java.util.Set;

/** Validates inference settings and hardware-profile ceilings at startup. */
public class InferencePropertiesValidator {
    private static final Set<String> WHISPER_MODEL_VARIANTS =
            Set.of("ggml-large-v3-turbo", "ggml-voxmedic-turbo-q8_0");

    public void validate(VetAssistantProperties properties) {
        Objects.requireNonNull(properties, "properties");
        HardwareProfile profile = HardwareProfile.fromId(properties.getHardware().getProfile());
        validateWhisper(properties.getWhisper(), profile);
        validateBielik(properties.getBielik(), profile);
    }

    private void validateWhisper(VetAssistantProperties.Whisper whisper, HardwareProfile profile) {
        require(!isBlank(whisper.getModelPath()), "whisper model path must not be blank");
        require(!isBlank(whisper.getModelAlias()), "whisper model alias must not be blank");
        require(
                WHISPER_MODEL_VARIANTS.contains(whisper.getModelVariant()),
                "Unsupported whisper model variant: " + whisper.getModelVariant());
        require(whisper.getThreads() > 0, "whisper threads must be greater than zero");
        require(
                whisper.getTimeout() != null
                        && !whisper.getTimeout().isZero()
                        && !whisper.getTimeout().isNegative(),
                "whisper timeout must be greater than zero");
        require(
                whisper.getComputePlacement() == profile.getWhisperComputePlacement(),
                "whisper compute placement does not match hardware profile " + profile.getId());
    }

    private void validateBielik(VetAssistantProperties.Bielik bielik, HardwareProfile profile) {
        require(!isBlank(bielik.getModelPath()), "Bielik model path must not be blank");
        require(!isBlank(bielik.getModelAlias()), "Bielik model alias must not be blank");
        require(!isBlank(bielik.getQuantization()), "Bielik quantization must not be blank");
        require(bielik.getCtxSize() > 0, "Bielik ctx-size must be greater than zero");
        require(
                bielik.getParallel() >= profile.getMinParallel()
                        && bielik.getParallel() <= profile.getMaxParallel(),
                "Bielik parallel does not match hardware profile " + profile.getId());
        require(bielik.getNGpuLayers() >= 0, "Bielik n-gpu-layers must not be negative");
        require(
                profile.getLoadMode().equals(bielik.getLoadMode()),
                "Bielik load-mode does not match hardware profile " + profile.getId());
        require(!isBlank(bielik.getKvCacheType()), "Bielik KV cache type must not be blank");
        require(
                bielik.getTemperature() >= 0.0 && bielik.getTemperature() <= 2.0,
                "Bielik temperature must be between 0.0 and 2.0");
        require(bielik.getMaxTokens() > 0, "Bielik max tokens must be greater than zero");
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new IllegalArgumentException(message);
        }
    }
}
