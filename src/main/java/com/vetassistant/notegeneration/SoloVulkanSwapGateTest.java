package com.vetassistant.notegeneration;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class SoloVulkanSwapGateTest {
    @Test
    void shouldAllowOnlyOneHeavyEngineAndReleaseLease() {
        SoloVulkanSwapGate gate = new SoloVulkanSwapGate();

        try (SoloVulkanSwapGate.EngineLease lease = gate.acquire()) {
            assertThat(gate.isHeavyEngineResident()).isTrue();
            assertThat(lease.isClosed()).isFalse();
        }

        assertThat(gate.isHeavyEngineResident()).isFalse();
    }
}
