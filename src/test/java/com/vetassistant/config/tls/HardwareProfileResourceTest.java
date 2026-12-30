package com.vetassistant.config.tls;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class HardwareProfileResourceTest {
    @Test
    void shouldDeclareProfilesInDeliveryOrderWithExactPlacements() {
        HardwareProfile hybrid = HardwareProfile.fromId("rtx-hybrid");
        assertThat(hybrid.getDeliveryOrder()).isEqualTo(1);
        assertThat(hybrid.getWhisperComputePlacement()).isEqualTo(ComputePlacement.VULKAN);
        assertThat(hybrid.getLlmComputePlacement()).isEqualTo(ComputePlacement.CUDA);
        assertThat(hybrid.getWhisperDeviceNode()).isEqualTo("/dev/dri");
        assertThat(hybrid.getMinParallel()).isEqualTo(2);
        assertThat(hybrid.getMaxParallel()).isEqualTo(3);
        assertThat(hybrid.getLlmVramMiB()).isEqualTo(10_240);

        HardwareProfile solo = HardwareProfile.fromId("solo-vulkan");
        assertThat(solo.getDeliveryOrder()).isEqualTo(2);
        assertThat(solo.getWhisperComputePlacement()).isEqualTo(ComputePlacement.VULKAN);
        assertThat(solo.getWhisperDeviceNode()).isEqualTo("/dev/dri");
        assertThat(solo.isSequentialSwap()).isTrue();
        assertThat(solo.getMaxResidentHeavyEngines()).isEqualTo(1);
        assertThat(solo.getLlmVramMiB()).isEqualTo(6_144);
        assertThat(solo.getTimeToSoapTypicalSeconds()).isEqualTo(70);
        assertThat(solo.getTimeToSoapCapSeconds()).isEqualTo(120);
        assertThat(solo.getCleanupTriggers())
                .containsExactlyInAnyOrder("completion", "failure", "cancel", "revocation");

        HardwareProfile rtx = HardwareProfile.fromId("rtx-cuda");
        assertThat(rtx.getDeliveryOrder()).isEqualTo(3);
        assertThat(rtx.getWhisperComputePlacement()).isEqualTo(ComputePlacement.CUDA);
        assertThat(rtx.getLlmComputePlacement()).isEqualTo(ComputePlacement.CUDA);
        assertThat(rtx.getMinParallel()).isEqualTo(1);
        assertThat(rtx.getMaxParallel()).isEqualTo(1);
        assertThat(rtx.getMaxResidentHeavyEngines()).isEqualTo(2);
        assertThat(rtx.getLlmVramMiB()).isEqualTo(6_144);
    }

    @Test
    void shouldEnforceHeapRamAndThreeRoomAudioCeilings() {
        VetAssistantProperties properties = validProperties("rtx-cuda");
        new InferencePropertiesValidator().validate(properties);

        assertThat(HardwareProfile.JVM_MIN_HEAP_MIB).isEqualTo(256);
        assertThat(HardwareProfile.JVM_MAX_HEAP_MIB).isEqualTo(1280);
        assertThat(properties.getResources().getHostRamBudgetMiB()).isEqualTo(8192);
        assertThat(properties.getResources().getRoomCount()).isEqualTo(3);
        assertThat(properties.getResources().getThreeRoomAudioBytes()).isEqualTo(172_800_000L);
        assertThat(properties.getResources().getVadQueueBudgetMiBPerRoom()).isLessThanOrEqualTo(15);
    }

    @Test
    void shouldEnforceRtXDeclaredVramAndSafetyBuffer() {
        VetAssistantProperties properties = validProperties("rtx-cuda");
        properties.getWhisper().setVramMiB(4096);
        properties.getBielik().setVramMiB(6144);
        new InferencePropertiesValidator().validate(properties);

        assertThat(properties.getWhisper().getVramMiB() + properties.getBielik().getVramMiB())
                .isLessThanOrEqualTo(10 * 1024);
        assertThat(
                        HardwareProfile.RTX_DEVICE_VRAM_MIB
                                - properties.getWhisper().getVramMiB()
                                - properties.getBielik().getVramMiB())
                .isGreaterThanOrEqualTo(2 * 1024);

        properties.getResources().setRtxVramCeilingMiB(8192);
        assertThatThrownBy(() -> new InferencePropertiesValidator().validate(properties))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("VRAM");
    }

    @Test
    void shouldRejectInvalidResourceAndMlockSettings() {
        VetAssistantProperties invalidHeap = validProperties("solo-vulkan");
        invalidHeap.getResources().setJvmMaxHeapMiB(1281);
        assertThatThrownBy(() -> new InferencePropertiesValidator().validate(invalidHeap))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("heap");

        VetAssistantProperties invalidRam = validProperties("solo-vulkan");
        invalidRam.getResources().setHostRamBudgetMiB(9000);
        assertThatThrownBy(() -> new InferencePropertiesValidator().validate(invalidRam))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("RAM");

        VetAssistantProperties invalidRooms = validProperties("solo-vulkan");
        invalidRooms.getResources().setRoomCount(2);
        assertThatThrownBy(() -> new InferencePropertiesValidator().validate(invalidRooms))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("room");

        VetAssistantProperties invalidLoadMode = validProperties("rtx-hybrid");
        invalidLoadMode.getBielik().setLoadMode("mmap+mlock");
        assertThatThrownBy(() -> new InferencePropertiesValidator().validate(invalidLoadMode))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("mlock");
    }

    @Test
    void shouldAllowConfigurableLoadModeWithoutHostMlock() {
        VetAssistantProperties properties = validProperties("rtx-hybrid");
        properties.getBielik().setLoadMode("mmap");
        new InferencePropertiesValidator().validate(properties);

        properties.getBielik().setLoadMode("none");
        new InferencePropertiesValidator().validate(properties);
    }

    private VetAssistantProperties validProperties(String id) {
        HardwareProfile profile = HardwareProfile.fromId(id);
        VetAssistantProperties properties = new VetAssistantProperties();
        properties.getHardware().setProfile(id);
        properties.getWhisper().setComputePlacement(profile.getWhisperComputePlacement());
        properties.getWhisper().setVramMiB(profile.getWhisperVramMiB());
        properties.getBielik().setParallel(profile.getMinParallel());
        properties.getBielik().setVramMiB(profile.getLlmVramMiB());
        properties.getBielik().setLoadMode("no-mlock");
        return properties;
    }
}
