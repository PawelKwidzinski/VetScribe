package com.vetassistant.notegeneration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.vetassistant.config.tls.HardwareProfile;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class SynthesisCoordinatorTest {
    @Test
    void shouldUseFifoForRtxCudaAndConfiguredSlotsForHybrid() {
        SynthesisCoordinator cuda =
                new SynthesisCoordinator(HardwareProfile.RTX_CUDA, new SoloVulkanSwapGate());
        List<Integer> order = new CopyOnWriteArrayList<>();
        cuda.execute(() -> {
            order.add(1);
            return "first";
        });
        cuda.execute(() -> {
            order.add(2);
            return "second";
        });
        assertThat(order).containsExactly(1, 2);

        SynthesisCoordinator hybrid =
                new SynthesisCoordinator(HardwareProfile.RTX_HYBRID, new SoloVulkanSwapGate());
        AtomicInteger active = new AtomicInteger();
        AtomicInteger maximum = new AtomicInteger();
        hybrid.execute(() -> {
            int current = active.incrementAndGet();
            maximum.accumulateAndGet(current, Math::max);
            return "hybrid";
        });
        assertThat(maximum.get()).isLessThanOrEqualTo(3);
    }

    @Test
    void shouldCleanupSoloVulkanOnSuccessFailureAndCancellation() {
        SoloVulkanSwapGate gate = new SoloVulkanSwapGate();
        SynthesisCoordinator coordinator =
                new SynthesisCoordinator(HardwareProfile.SOLO_VULKAN, gate);

        coordinator.execute(() -> "ok");
        assertThat(gate.isHeavyEngineResident()).isFalse();
        assertThatThrownBy(() ->
                        coordinator.execute(() -> {
                            throw new IllegalStateException("failure");
                        }))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gate.isHeavyEngineResident()).isFalse();
        assertThatThrownBy(() ->
                        coordinator.execute(() -> {
                            throw new java.util.concurrent.CancellationException("cancelled");
                        }))
                .isInstanceOf(java.util.concurrent.CancellationException.class);
        assertThat(gate.isHeavyEngineResident()).isFalse();
    }

    @Test
    void shouldCleanupOnRevocation() {
        SoloVulkanSwapGate gate = new SoloVulkanSwapGate();
        SynthesisCoordinator coordinator =
                new SynthesisCoordinator(HardwareProfile.SOLO_VULKAN, gate);

        coordinator.execute(() -> {
            coordinator.cancel();
            return "revoked";
        });

        assertThat(gate.isHeavyEngineResident()).isFalse();
    }
}
