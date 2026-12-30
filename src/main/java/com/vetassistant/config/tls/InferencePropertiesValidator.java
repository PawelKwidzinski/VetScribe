package com.vetassistant.config.tls;

import java.util.Locale;
import java.util.Objects;
import java.util.Set;

/** Validates inference settings and hardware-profile ceilings at startup. */
public class InferencePropertiesValidator {
    private static final Set<String> WHISPER_MODEL_VARIANTS =
            Set.of("ggml-large-v3-turbo", "ggml-voxmedic-turbo-q8_0");
    private static final Set<String> LOAD_MODES_WITHOUT_HOST_MLOCK =
            Set.of("no-mlock", "mmap", "none", "auto", "dio");
    private static final Set<String> FORBIDDEN_LOAD_MODES = Set.of("mlock", "mmap+mlock");
    private static final long MIB = 1024L * 1024L;

    public void validate(VetAssistantProperties properties) {
        Objects.requireNonNull(properties, "properties");
        require(properties.getHardware() != null, "hardware configuration must not be null");
        require(properties.getWhisper() != null, "whisper configuration must not be null");
        require(properties.getBielik() != null, "Bielik configuration must not be null");
        require(properties.getResources() != null, "resource configuration must not be null");
        HardwareProfile profile = HardwareProfile.fromId(properties.getHardware().getProfile());
        validateResources(properties.getResources());
        validateWhisper(properties.getWhisper(), profile);
        validateBielik(properties.getBielik(), profile);
        validateTopology(properties, profile);
    }

    private void validateResources(VetAssistantProperties.Resources resources) {
        require(
                resources.getJvmMinHeapMiB() == HardwareProfile.JVM_MIN_HEAP_MIB
                        && resources.getJvmMaxHeapMiB() == HardwareProfile.JVM_MAX_HEAP_MIB,
                "JVM heap must be exactly -Xms256m -Xmx1280m");
        require(
                resources.getHostRamBudgetMiB() > 0
                        && resources.getHostRamBudgetMiB() <= HardwareProfile.HOST_RAM_CEILING_MIB,
                "host RAM budget must not exceed the 8192 MiB safety envelope");
        require(
                resources.getRoomCount() == HardwareProfile.ROOM_COUNT,
                "exactly three rooms are required for the audio budget");
        require(
                resources.getPcmBytesPerRoom() == HardwareProfile.ROOM_PCM_BYTES,
                "each room PCM buffer must be 57600000 bytes");
        require(
                resources.getVadQueueBudgetMiBPerRoom() > 0
                        && resources.getVadQueueBudgetMiBPerRoom()
                                <= HardwareProfile.VAD_QUEUE_BUDGET_MIB_PER_ROOM,
                "VAD/queue budget must not exceed 15 MiB per room");
        require(
                resources.getRtxDeviceVramMiB() == HardwareProfile.RTX_DEVICE_VRAM_MIB,
                "RTX device VRAM must be declared as 12288 MiB (12 GiB)");
        require(
                resources.getRtxVramCeilingMiB() > 0
                        && resources.getRtxVramCeilingMiB()
                                <= HardwareProfile.RTX_TOTAL_VRAM_CEILING_MIB,
                "RTX VRAM ceiling must not exceed 10240 MiB (10 GiB)");
        require(
                resources.getRtxSafetyBufferMiB() >= HardwareProfile.RTX_SAFETY_BUFFER_MIB,
                "RTX VRAM safety buffer must be at least 2048 MiB (2 GiB)");
        require(
                (long) resources.getRtxVramCeilingMiB() + resources.getRtxSafetyBufferMiB()
                        <= resources.getRtxDeviceVramMiB(),
                "RTX VRAM ceiling must leave the declared safety buffer");

        long audioBytes = resources.getThreeRoomAudioBytes();
        require(
                audioBytes == HardwareProfile.THREE_ROOM_AUDIO_BYTES,
                "three-room audio buffers must total 172800000 bytes (approximately 173 MB)");
        long minimumRamMiB =
                resources.getJvmMaxHeapMiB()
                        + (audioBytes + MIB - 1) / MIB
                        + (resources.getTotalVadQueueBytes() + MIB - 1) / MIB;
        require(
                resources.getHostRamBudgetMiB() >= minimumRamMiB,
                "host RAM budget is too small for the JVM, audio, and VAD/queue ceilings");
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
        require(!isBlank(whisper.getDevice()), "whisper device must not be blank");
        require(whisper.getVramMiB() >= 0, "whisper VRAM budget must not be negative");
        require(
                whisper.getVramMiB() <= profile.getWhisperVramMiB(),
                "whisper VRAM budget exceeds the " + profile.getId() + " ceiling");
        if (whisper.getComputePlacement() != ComputePlacement.CPU) {
            require(whisper.getVramMiB() > 0, "GPU whisper placement requires a VRAM budget");
        }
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
        String loadMode =
                bielik.getLoadMode() == null ? "" : bielik.getLoadMode().toLowerCase(Locale.ROOT);
        require(
                LOAD_MODES_WITHOUT_HOST_MLOCK.contains(loadMode)
                        && !FORBIDDEN_LOAD_MODES.contains(loadMode),
                "Bielik load-mode must be configurable without host mlock pinning");
        require(!isBlank(bielik.getKvCacheType()), "Bielik KV cache type must not be blank");
        require(
                bielik.getTemperature() >= 0.0 && bielik.getTemperature() <= 2.0,
                "Bielik temperature must be between 0.0 and 2.0");
        require(bielik.getMaxTokens() > 0, "Bielik max tokens must be greater than zero");
        require(bielik.getVramMiB() >= 0, "Bielik VRAM budget must not be negative");
        require(
                bielik.getVramMiB() <= profile.getLlmVramMiB(),
                "Bielik VRAM budget exceeds the " + profile.getId() + " ceiling");
        if (profile.getLlmComputePlacement() != ComputePlacement.CPU) {
            require(bielik.getVramMiB() > 0, "GPU Bielik placement requires a VRAM budget");
        }
    }

    private void validateTopology(VetAssistantProperties properties, HardwareProfile profile) {
        long nvidiaVramMiB = 0;
        if (properties.getWhisper().getComputePlacement() == ComputePlacement.CUDA) {
            nvidiaVramMiB += properties.getWhisper().getVramMiB();
        }
        if (profile.getLlmComputePlacement() == ComputePlacement.CUDA) {
            nvidiaVramMiB += properties.getBielik().getVramMiB();
        }
        VetAssistantProperties.Resources resources = properties.getResources();
        if (profile == HardwareProfile.RTX_CUDA || profile == HardwareProfile.RTX_HYBRID) {
            require(
                    nvidiaVramMiB <= resources.getRtxVramCeilingMiB(),
                    "declared NVIDIA VRAM exceeds the profile ceiling");
            require(
                    resources.getRtxDeviceVramMiB() - nvidiaVramMiB
                            >= resources.getRtxSafetyBufferMiB(),
                    "declared NVIDIA VRAM leaves less than the required safety buffer");
        }
        if (profile == HardwareProfile.RTX_CUDA) {
            require(
                    nvidiaVramMiB <= HardwareProfile.RTX_TOTAL_VRAM_CEILING_MIB,
                    "rtx-cuda Whisper + LLM VRAM must not exceed 10 GiB");
            require(
                    resources.getRtxDeviceVramMiB() - nvidiaVramMiB
                            >= HardwareProfile.RTX_SAFETY_BUFFER_MIB,
                    "rtx-cuda must leave at least 2 GiB VRAM safety buffer");
        }
        if (profile.isSequentialSwap()) {
            require(
                    profile.getMaxResidentHeavyEngines() == 1,
                    "solo-vulkan permits only one heavy engine resident");
            require(
                    Math.max(
                                    properties.getWhisper().getVramMiB(),
                                    properties.getBielik().getVramMiB())
                            <= profile.getLlmVramMiB(),
                    "solo-vulkan heavy-engine VRAM ceiling exceeded");
        }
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
