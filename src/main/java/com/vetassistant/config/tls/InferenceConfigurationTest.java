package com.vetassistant.config.tls;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

class InferenceConfigurationTest {
    private final ApplicationContextRunner contextRunner =
            new ApplicationContextRunner().withUserConfiguration(InferenceConfiguration.class);

    @Test
    void shouldUseValidDefaults() {
        // AC-1/AC-2: the default configuration is complete and valid.
        contextRunner.run(context -> {
            assertThat(context).hasSingleBean(VetAssistantProperties.class);
            VetAssistantProperties properties = context.getBean(VetAssistantProperties.class);
            assertThat(properties.getHardware().getProfile()).isEqualTo("rtx-hybrid");
            assertThat(properties.getWhisper().getModelVariant()).isEqualTo("ggml-large-v3-turbo");
            assertThat(properties.getWhisper().getThreads()).isEqualTo(4);
            assertThat(properties.getWhisper().getTimeout()).isEqualTo(Duration.ofSeconds(60));
            assertThat(properties.getBielik().getParallel()).isEqualTo(2);
            assertThat(properties.getBielik().isJsonGrammar()).isTrue();
        });
    }

    @Test
    void shouldBindWhisperSettings() {
        // AC-1: whisper.cpp variants, placement, timeout and fallback are bindable.
        contextRunner
                .withPropertyValues(
                        "vetassistant.hardware.profile=rtx-cuda",
                        "vetassistant.bielik.parallel=1",
                        "vetassistant.whisper.model-variant=ggml-voxmedic-turbo-q8_0",
                        "vetassistant.whisper.model-alias=voxmedic",
                        "vetassistant.whisper.threads=8",
                        "vetassistant.whisper.compute-placement=CUDA",
                        "vetassistant.whisper.timeout=30s",
                        "vetassistant.whisper.no-fallback=false")
                .run(context -> {
                    VetAssistantProperties properties =
                            context.getBean(VetAssistantProperties.class);
                    assertThat(properties.getWhisper().getModelVariant())
                            .isEqualTo("ggml-voxmedic-turbo-q8_0");
                    assertThat(properties.getWhisper().getModelAlias()).isEqualTo("voxmedic");
                    assertThat(properties.getWhisper().getThreads()).isEqualTo(8);
                    assertThat(properties.getWhisper().getComputePlacement())
                            .isEqualTo(ComputePlacement.CUDA);
                    assertThat(properties.getWhisper().getTimeout())
                            .isEqualTo(Duration.ofSeconds(30));
                    assertThat(properties.getWhisper().isNoFallback()).isFalse();
                });
    }

    @Test
    void shouldBindBielikSettings() {
        // AC-2: every Bielik GGUF and inference setting is bindable.
        contextRunner
                .withPropertyValues(
                        "vetassistant.bielik.model-alias=custom-bielik",
                        "vetassistant.bielik.quantization=Q5_K_M",
                        "vetassistant.bielik.ctx-size=8192",
                        "vetassistant.bielik.parallel=3",
                        "vetassistant.bielik.n-gpu-layers=8",
                        "vetassistant.bielik.load-mode=no-mlock",
                        "vetassistant.bielik.kv-cache-type=FP16",
                        "vetassistant.bielik.temperature=0.4",
                        "vetassistant.bielik.max-tokens=2048",
                        "vetassistant.bielik.json-grammar=false")
                .run(context -> {
                    VetAssistantProperties.Bielik bielik =
                            context.getBean(VetAssistantProperties.class).getBielik();
                    assertThat(bielik.getModelAlias()).isEqualTo("custom-bielik");
                    assertThat(bielik.getQuantization()).isEqualTo("Q5_K_M");
                    assertThat(bielik.getCtxSize()).isEqualTo(8192);
                    assertThat(bielik.getParallel()).isEqualTo(3);
                    assertThat(bielik.getNGpuLayers()).isEqualTo(8);
                    assertThat(bielik.getLoadMode()).isEqualTo("no-mlock");
                    assertThat(bielik.getKvCacheType()).isEqualTo("FP16");
                    assertThat(bielik.getTemperature()).isEqualTo(0.4);
                    assertThat(bielik.getMaxTokens()).isEqualTo(2048);
                    assertThat(bielik.isJsonGrammar()).isFalse();
                });
    }

    @Test
    void shouldSelectHardwareProfilePresets() {
        // AC-3: all deployment profiles have deterministic presets.
        assertThat(HardwareProfile.fromId("rtx-hybrid").getWhisperComputePlacement())
                .isEqualTo(ComputePlacement.VULKAN);
        assertThat(HardwareProfile.fromId("rtx-hybrid").getMinParallel()).isEqualTo(2);
        assertThat(HardwareProfile.fromId("rtx-hybrid").getMaxParallel()).isEqualTo(3);
        assertThat(HardwareProfile.fromId("solo-vulkan").getWhisperComputePlacement())
                .isEqualTo(ComputePlacement.VULKAN);
        assertThat(HardwareProfile.fromId("solo-vulkan").getMinParallel()).isEqualTo(1);
        assertThat(HardwareProfile.fromId("rtx-cuda").getWhisperComputePlacement())
                .isEqualTo(ComputePlacement.CUDA);
        assertThat(HardwareProfile.fromId("rtx-cuda").getMaxParallel()).isEqualTo(1);
    }

    @Test
    void shouldRejectUnknownHardwareProfile() {
        // AC-3: unknown environment selections fail fast.
        contextRunner
                .withPropertyValues("vetassistant.hardware.profile=unknown")
                .run(context -> assertThat(context).hasFailed());
    }

    @Test
    void shouldRejectProfileCeilingViolations() {
        // AC-3: profile-specific concurrency and placement ceilings are enforced.
        contextRunner
                .withPropertyValues(
                        "vetassistant.hardware.profile=rtx-cuda",
                        "vetassistant.whisper.compute-placement=CUDA",
                        "vetassistant.bielik.parallel=2")
                .run(context -> assertThat(context).hasFailed());
        contextRunner
                .withPropertyValues(
                        "vetassistant.hardware.profile=solo-vulkan",
                        "vetassistant.bielik.parallel=1",
                        "vetassistant.bielik.load-mode=mlock")
                .run(context -> assertThat(context).hasFailed());
    }

    @Test
    void shouldRejectUnknownWhisperModelVariant() {
        // AC-1: only the two supported model variants are accepted.
        VetAssistantProperties properties = new VetAssistantProperties();
        properties.getWhisper().setModelVariant("unknown-model");

        assertThatThrownBy(() -> new InferencePropertiesValidator().validate(properties))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("model variant");
    }
}
