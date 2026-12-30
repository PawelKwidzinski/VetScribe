package com.vetassistant.config.tls;

import java.util.Set;

/**
 * Hardware profile presets and their resource ceilings.
 *
 * <p>The values in this enum are the deployment contract shared by the Java validator and the
 * Compose presets. VRAM values are declarations used for admission control, not measurements of a
 * particular GPU.
 */
public enum HardwareProfile {
    RTX_HYBRID(
            "rtx-hybrid",
            1,
            ComputePlacement.VULKAN,
            ComputePlacement.CUDA,
            "/dev/dri",
            2,
            3,
            2048,
            10240,
            2,
            false,
            30,
            45,
            Set.of()),
    SOLO_VULKAN(
            "solo-vulkan",
            2,
            ComputePlacement.VULKAN,
            ComputePlacement.VULKAN,
            "/dev/dri",
            1,
            1,
            4096,
            6144,
            1,
            true,
            70,
            120,
            Set.of("completion", "failure", "cancel", "revocation")),
    RTX_CUDA(
            "rtx-cuda",
            3,
            ComputePlacement.CUDA,
            ComputePlacement.CUDA,
            "0",
            1,
            1,
            4096,
            6144,
            2,
            false,
            30,
            45,
            Set.of());

    public static final int HOST_RAM_CEILING_MIB = 8 * 1024;
    public static final int JVM_MIN_HEAP_MIB = 256;
    public static final int JVM_MAX_HEAP_MIB = 1280;
    public static final int ROOM_COUNT = 3;
    public static final long ROOM_PCM_BYTES = 57_600_000L;
    public static final long THREE_ROOM_AUDIO_BYTES = ROOM_COUNT * ROOM_PCM_BYTES;
    public static final int VAD_QUEUE_BUDGET_MIB_PER_ROOM = 15;
    public static final int RTX_DEVICE_VRAM_MIB = 12 * 1024;
    public static final int RTX_TOTAL_VRAM_CEILING_MIB = 10 * 1024;
    public static final int RTX_SAFETY_BUFFER_MIB = 2 * 1024;

    private final String id;
    private final int deliveryOrder;
    private final ComputePlacement whisperComputePlacement;
    private final ComputePlacement llmComputePlacement;
    private final String whisperDeviceNode;
    private final int minParallel;
    private final int maxParallel;
    private final int whisperVramMiB;
    private final int llmVramMiB;
    private final int maxResidentHeavyEngines;
    private final boolean sequentialSwap;
    private final int timeToSoapTypicalSeconds;
    private final int timeToSoapCapSeconds;
    private final Set<String> cleanupTriggers;

    HardwareProfile(
            String id,
            int deliveryOrder,
            ComputePlacement whisperComputePlacement,
            ComputePlacement llmComputePlacement,
            String whisperDeviceNode,
            int minParallel,
            int maxParallel,
            int whisperVramMiB,
            int llmVramMiB,
            int maxResidentHeavyEngines,
            boolean sequentialSwap,
            int timeToSoapTypicalSeconds,
            int timeToSoapCapSeconds,
            Set<String> cleanupTriggers) {
        this.id = id;
        this.deliveryOrder = deliveryOrder;
        this.whisperComputePlacement = whisperComputePlacement;
        this.llmComputePlacement = llmComputePlacement;
        this.whisperDeviceNode = whisperDeviceNode;
        this.minParallel = minParallel;
        this.maxParallel = maxParallel;
        this.whisperVramMiB = whisperVramMiB;
        this.llmVramMiB = llmVramMiB;
        this.maxResidentHeavyEngines = maxResidentHeavyEngines;
        this.sequentialSwap = sequentialSwap;
        this.timeToSoapTypicalSeconds = timeToSoapTypicalSeconds;
        this.timeToSoapCapSeconds = timeToSoapCapSeconds;
        this.cleanupTriggers = Set.copyOf(cleanupTriggers);
    }

    public static HardwareProfile fromId(String id) {
        if (id != null) {
            for (HardwareProfile profile : values()) {
                if (profile.id.equals(id)) {
                    return profile;
                }
            }
        }
        throw new IllegalArgumentException("Unknown hardware profile: " + id);
    }

    public String getId() {
        return id;
    }

    public int getDeliveryOrder() {
        return deliveryOrder;
    }

    public ComputePlacement getWhisperComputePlacement() {
        return whisperComputePlacement;
    }

    public ComputePlacement getLlmComputePlacement() {
        return llmComputePlacement;
    }

    public String getWhisperDeviceNode() {
        return whisperDeviceNode;
    }

    public int getMinParallel() {
        return minParallel;
    }

    public int getMaxParallel() {
        return maxParallel;
    }

    /** Project alias for llama.cpp's memory-mapped loading mode. */
    public String getLoadMode() {
        return "no-mlock";
    }

    public int getWhisperVramMiB() {
        return whisperVramMiB;
    }

    public int getLlmVramMiB() {
        return llmVramMiB;
    }

    public int getMaxResidentHeavyEngines() {
        return maxResidentHeavyEngines;
    }

    public boolean isSequentialSwap() {
        return sequentialSwap;
    }

    public int getTimeToSoapTypicalSeconds() {
        return timeToSoapTypicalSeconds;
    }

    public int getTimeToSoapCapSeconds() {
        return timeToSoapCapSeconds;
    }

    public Set<String> getCleanupTriggers() {
        return cleanupTriggers;
    }

    /** Declared NVIDIA VRAM for this preset, excluding the AMD iGPU allocation. */
    public long getDeclaredNvidiaVramMiB() {
        long total = 0;
        if (whisperComputePlacement == ComputePlacement.CUDA) {
            total += whisperVramMiB;
        }
        if (llmComputePlacement == ComputePlacement.CUDA) {
            total += llmVramMiB;
        }
        return total;
    }

    public long getNvidiaSafetyBufferMiB() {
        return RTX_DEVICE_VRAM_MIB - getDeclaredNvidiaVramMiB();
    }
}
