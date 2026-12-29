package com.vetassistant.config.tls;

/** Hardware profile presets and their inference ceilings. */
public enum HardwareProfile {
    RTX_HYBRID("rtx-hybrid", ComputePlacement.VULKAN, 2, 3, "no-mlock"),
    SOLO_VULKAN("solo-vulkan", ComputePlacement.VULKAN, 1, 1, "no-mlock"),
    RTX_CUDA("rtx-cuda", ComputePlacement.CUDA, 1, 1, "no-mlock");

    private final String id;
    private final ComputePlacement whisperComputePlacement;
    private final int minParallel;
    private final int maxParallel;
    private final String loadMode;

    HardwareProfile(
            String id,
            ComputePlacement whisperComputePlacement,
            int minParallel,
            int maxParallel,
            String loadMode) {
        this.id = id;
        this.whisperComputePlacement = whisperComputePlacement;
        this.minParallel = minParallel;
        this.maxParallel = maxParallel;
        this.loadMode = loadMode;
    }

    public static HardwareProfile fromId(String id) {
        for (HardwareProfile profile : values()) {
            if (profile.id.equals(id)) {
                return profile;
            }
        }
        throw new IllegalArgumentException("Unknown hardware profile: " + id);
    }

    public String getId() {
        return id;
    }

    public ComputePlacement getWhisperComputePlacement() {
        return whisperComputePlacement;
    }

    public int getMinParallel() {
        return minParallel;
    }

    public int getMaxParallel() {
        return maxParallel;
    }

    public String getLoadMode() {
        return loadMode;
    }
}
