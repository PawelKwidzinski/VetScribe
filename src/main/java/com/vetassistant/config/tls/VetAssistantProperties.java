package com.vetassistant.config.tls;

import java.time.Duration;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Externalized runtime configuration; all state remains volatile. */
@Getter
@Setter
@ConfigurationProperties(prefix = "vetassistant")
public class VetAssistantProperties {
    private Hardware hardware = new Hardware();
    private Whisper whisper = new Whisper();
    private Bielik bielik = new Bielik();
    private Vad vad = new Vad();
    private Resources resources = new Resources();

    @Getter
    @Setter
    public static class Hardware {
        private String profile = "rtx-hybrid";
    }

    @Getter
    @Setter
    public static class Whisper {
        private String modelPath = "/app/models/ggml-large-v3-turbo.bin";
        private String modelAlias = "large-v3-turbo";
        private String modelVariant = "ggml-large-v3-turbo";
        private int threads = 4;
        private ComputePlacement computePlacement = ComputePlacement.VULKAN;
        private Duration timeout = Duration.ofSeconds(60);
        private boolean noFallback = true;
        private String serverUrl = "http://127.0.0.1:8081";
        private String language = "pl";
        private String device = "0";

        /** Declared VRAM budget; the validator caps it by the selected profile. */
        private int vramMiB = 2048;
    }

    @Getter
    @Setter
    public static class Vad {
        private String modelPath = "/app/models/silero_vad.onnx";
        private boolean spectralFallback = true;
    }

    @Getter
    @Setter
    public static class Bielik {
        private String modelPath = "/app/models/Bielik-11B-v3.2-Instruct.Q4_K_M.gguf";
        private String modelAlias = "bielik-11b";
        private String quantization = "Q4_K_M";
        private int ctxSize = 4096;
        private int parallel = 2;
        private int nGpuLayers = 12;
        private String loadMode = "no-mlock";
        private String kvCacheType = "FP32";
        private double temperature = 0.2;
        private int maxTokens = 1024;
        private boolean jsonGrammar = true;
        private String serverUrl = "http://127.0.0.1:8082";
        private Duration timeout = Duration.ofSeconds(120);

        /** Declared VRAM budget; no host mlock is required by the deployment presets. */
        private int vramMiB = 6144;
    }

    /** Host and device admission-control limits. */
    @Getter
    @Setter
    public static class Resources {
        private int hostRamBudgetMiB = HardwareProfile.HOST_RAM_CEILING_MIB;
        private int jvmMinHeapMiB = HardwareProfile.JVM_MIN_HEAP_MIB;
        private int jvmMaxHeapMiB = HardwareProfile.JVM_MAX_HEAP_MIB;
        private int roomCount = HardwareProfile.ROOM_COUNT;
        private long pcmBytesPerRoom = HardwareProfile.ROOM_PCM_BYTES;
        private int vadQueueBudgetMiBPerRoom = HardwareProfile.VAD_QUEUE_BUDGET_MIB_PER_ROOM;
        private int rtxDeviceVramMiB = HardwareProfile.RTX_DEVICE_VRAM_MIB;
        private int rtxVramCeilingMiB = HardwareProfile.RTX_TOTAL_VRAM_CEILING_MIB;
        private int rtxSafetyBufferMiB = HardwareProfile.RTX_SAFETY_BUFFER_MIB;

        public long getThreeRoomAudioBytes() {
            return roomCount * pcmBytesPerRoom;
        }

        public long getTotalVadQueueBytes() {
            return roomCount * vadQueueBudgetMiBPerRoom * 1024L * 1024L;
        }
    }
}
