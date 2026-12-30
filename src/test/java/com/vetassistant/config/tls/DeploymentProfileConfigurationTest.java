package com.vetassistant.config.tls;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;

class DeploymentProfileConfigurationTest {
    private static final Path ROOT = Path.of("").toAbsolutePath();

    @Test
    void shouldConfigureHybridFirstWithAmdIgpuAndRtxParallelSlots() throws IOException {
        Map<String, Object> compose = loadCompose("compose.rtx-hybrid.yml");
        assertThat(compose.get("x-vetassistant-profile")).isEqualTo("rtx-hybrid");
        assertThat(compose.get("x-vetassistant-delivery-order")).isEqualTo(1);
        Map<String, Object> ceiling = map(compose.get("x-vetassistant-resource-ceiling"));
        assertThat(ceiling.get("hostRamMiB")).isEqualTo(8192);
        assertThat(ceiling.get("jvmMinHeapMiB")).isEqualTo(256);
        assertThat(ceiling.get("jvmMaxHeapMiB")).isEqualTo(1280);
        assertThat(ceiling.get("audioBytes")).isEqualTo(172_800_000);
        assertThat(ceiling.get("nvidiaDeviceMiB")).isEqualTo(12_288);
        assertThat(ceiling.get("nvidiaSafetyBufferMiB")).isEqualTo(2_048);
        assertThat(ceiling.get("declaredLlmVramMiB")).isEqualTo(10_240);
        assertThat(ceiling.get("declaredNvidiaVramMiB")).isEqualTo(10_240);

        Map<String, Object> services = map(compose.get("services"));
        Map<String, Object> whisper = map(services.get("whisper"));
        assertThat(whisper.get("volumes").toString()).contains("/dev/dri:/dev/dri");
        assertThat(whisper.get("environment").toString()).contains("GGML_VULKAN=1");
        Map<String, Object> bielik = map(services.get("bielik"));
        assertThat(bielik.get("environment").toString()).contains("GGML_CUDA=1");
        assertThat(bielik.get("environment").toString())
                .contains("BIELIK_N_GPU_LAYERS")
                .contains("${BIELIK_N_GPU_LAYERS:-50}");
        assertThat(bielik.get("environment").toString())
                .contains("BIELIK_CTX_SIZE")
                .contains("8192");
        Map<String, Object> app = map(services.get("app"));
        assertThat(app.get("environment").toString())
                .contains("VETASSISTANT_BIELIK_VRAMMIB")
                .contains("10240");
        assertThat(bielik.get("environment").toString())
                .contains("BIELIK_PARALLEL")
                .contains("${BIELIK_PARALLEL:-2}");
        assertThat(Files.readString(ROOT.resolve("scripts/llama-entrypoint.sh")))
                .contains("--parallel");
    }

    @Test
    void shouldConfigureSoloSecondWithSequentialCleanupAndLatencyBudgets() throws IOException {
        Map<String, Object> compose = loadCompose("compose.yml");
        assertThat(compose.get("x-vetassistant-profile")).isEqualTo("solo-vulkan");
        assertThat(compose.get("x-vetassistant-delivery-order")).isEqualTo(2);
        Map<String, Object> orchestration = map(compose.get("x-vetassistant-orchestration"));
        assertThat(orchestration.get("sequentialSwap")).isEqualTo(true);
        assertThat(orchestration.get("maxResidentHeavyEngines")).isEqualTo(1);
        assertThat(orchestration.get("timeToSoapTypicalSeconds")).isEqualTo(70);
        assertThat(orchestration.get("timeToSoapCapSeconds")).isEqualTo(120);
        assertThat(orchestration.get("cleanupTriggers").toString())
                .contains("completion", "failure", "cancel", "revocation");
        Map<String, Object> services = map(compose.get("services"));
        assertThat(services.get("whisper").toString()).contains("solo-vulkan-whisper");
        assertThat(services.get("bielik").toString()).contains("solo-vulkan-bielik");
        assertThat(Files.readString(ROOT.resolve("scripts/inference-lifecycle.sh")))
                .contains("completion", "failure", "cancel", "revocation");
    }

    @Test
    void shouldConfigureRtXLastWithResidentEnginesAndSingleFifoSlot() throws IOException {
        Map<String, Object> compose = loadCompose("compose.rtx.yml");
        assertThat(compose.get("x-vetassistant-profile")).isEqualTo("rtx-cuda");
        assertThat(compose.get("x-vetassistant-delivery-order")).isEqualTo(3);
        Map<String, Object> ceiling = map(compose.get("x-vetassistant-resource-ceiling"));
        assertThat(ceiling.get("nvidiaDeviceMiB")).isEqualTo(12_288);
        assertThat(ceiling.get("nvidiaTotalMiB")).isEqualTo(10_240);
        assertThat(ceiling.get("nvidiaSafetyBufferMiB")).isEqualTo(2_048);
        assertThat(ceiling.get("declaredNvidiaVramMiB")).isEqualTo(10_240);
        Map<String, Object> orchestration = map(compose.get("x-vetassistant-orchestration"));
        assertThat(orchestration.get("queue")).isEqualTo("FIFO");
        assertThat(orchestration.get("parallel")).isEqualTo(1);
        assertThat(orchestration.get("roomFinishes")).isEqualTo(3);
        Map<String, Object> services = map(compose.get("services"));
        assertThat(services.get("whisper").toString()).contains("GGML_CUDA=1");
        assertThat(services.get("bielik").toString()).contains("BIELIK_PARALLEL").contains("1");
        assertThat(Files.readString(ROOT.resolve("scripts/llama-entrypoint.sh")))
                .contains("--parallel");
    }

    @Test
    void shouldPackageOnlyRequiredRuntimeAssets() throws IOException {
        String dockerfile = Files.readString(ROOT.resolve("Dockerfile"));
        assertThat(dockerfile).contains("srw-vet-pl.csv", "Baza Terminologii");
        assertThat(dockerfile).doesNotContain("COPY assets ./assets");
    }

    @Test
    void shouldUseNoBuildOfflineProductionOverrideAndBindMountedTls() throws IOException {
        String production = Files.readString(ROOT.resolve("compose.prod.yml"));
        assertThat(production).contains("pull_policy: never");
        assertThat(production).doesNotContain("mvn ", "spring-boot:run");
        for (String file : List.of("compose.yml", "compose.rtx-hybrid.yml", "compose.rtx.yml")) {
            String compose = Files.readString(ROOT.resolve(file));
            assertThat(compose).contains("./certs/keystore.p12:/app/certs/keystore.p12:ro");
            assertThat(compose).contains("-Xms256m", "-Xmx1280m");
            assertThat(compose)
                    .doesNotContain("build:", "telemetry_endpoint", "OTEL_EXPORTER_OTLP_ENDPOINT");
        }
    }

    private Map<String, Object> loadCompose(String file) throws IOException {
        Yaml yaml = new Yaml(new SafeConstructor(new LoaderOptions()));
        return yaml.load(Files.readString(ROOT.resolve(file)));
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> map(Object value) {
        return (Map<String, Object>) value;
    }
}
