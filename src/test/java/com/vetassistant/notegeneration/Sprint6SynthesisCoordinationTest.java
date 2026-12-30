package com.vetassistant.notegeneration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.vetassistant.config.tls.HardwareProfile;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.BooleanSupplier;
import org.junit.jupiter.api.Test;

class Sprint6SynthesisCoordinationTest {
    @Test
    void shouldRunCudaRoomsInDeterministicFifoOrder() throws Exception {
        // AC-049-1/2: rtx-cuda has one slot and three simultaneous finishes retain FIFO order.
        SynthesisCoordinator coordinator =
                new SynthesisCoordinator(HardwareProfile.RTX_CUDA, new SoloVulkanSwapGate());
        ExecutorService executor = Executors.newFixedThreadPool(3);
        try {
            CountDownLatch firstStarted = new CountDownLatch(1);
            CountDownLatch release = new CountDownLatch(1);
            List<Integer> order = new CopyOnWriteArrayList<>();
            Future<?> first =
                    executor.submit(() ->
                            coordinator.executeForRoom(
                                    1,
                                    () -> {
                                        order.add(1);
                                        firstStarted.countDown();
                                        await(release);
                                        return 1;
                                    }));
            assertThat(firstStarted.await(2, TimeUnit.SECONDS)).isTrue();
            Future<?> second = submitRoom(executor, coordinator, 2, order, release);
            awaitUntil(() -> coordinator.queuePosition(2) != null);
            Future<?> third = submitRoom(executor, coordinator, 3, order, release);
            awaitUntil(() -> coordinator.queuePosition(3) != null);

            assertThat(coordinator.parallelSlots()).isEqualTo(1);
            assertThat(coordinator.queuePosition(1)).isEqualTo(1);
            assertThat(coordinator.queuePosition(2)).isEqualTo(2);
            assertThat(coordinator.queuePosition(3)).isEqualTo(3);
            release.countDown();
            first.get(2, TimeUnit.SECONDS);
            second.get(2, TimeUnit.SECONDS);
            third.get(2, TimeUnit.SECONDS);
            assertThat(order).containsExactly(1, 2, 3);
            assertThat(coordinator.queuePosition(1)).isNull();
            assertThat(coordinator.queuePosition(2)).isNull();
            assertThat(coordinator.queuePosition(3)).isNull();
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    void shouldUseConfiguredHybridSlotsWithoutExceedingCeiling() throws Exception {
        // AC-049-1/2: hybrid permits two (and at most three) concurrent synthesis slots.
        SynthesisCoordinator coordinator =
                new SynthesisCoordinator(HardwareProfile.RTX_HYBRID, new SoloVulkanSwapGate(), 2);
        ExecutorService executor = Executors.newFixedThreadPool(3);
        AtomicInteger active = new AtomicInteger();
        AtomicInteger maximum = new AtomicInteger();
        CountDownLatch release = new CountDownLatch(1);
        try {
            Future<?> first = submitHybrid(executor, coordinator, 1, active, maximum, release);
            Future<?> second = submitHybrid(executor, coordinator, 2, active, maximum, release);
            awaitUntil(() -> coordinator.activeSynthesisCount() == 2);
            Future<?> third = submitHybrid(executor, coordinator, 3, active, maximum, release);
            awaitUntil(() -> coordinator.queuePosition(3) != null);
            assertThat(coordinator.parallelSlots()).isEqualTo(2);
            assertThat(maximum.get()).isEqualTo(2);
            assertThat(coordinator.queuePosition(3)).isEqualTo(3);
            release.countDown();
            first.get(2, TimeUnit.SECONDS);
            second.get(2, TimeUnit.SECONDS);
            third.get(2, TimeUnit.SECONDS);
            assertThat(maximum.get()).isLessThanOrEqualTo(2);
            assertThat(coordinator.activeSynthesisCount()).isZero();
        } finally {
            release.countDown();
            executor.shutdownNow();
        }
        assertThatThrownBy(() ->
                        new SynthesisCoordinator(
                                HardwareProfile.RTX_HYBRID, new SoloVulkanSwapGate(), 1))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() ->
                        new SynthesisCoordinator(
                                HardwareProfile.RTX_HYBRID, new SoloVulkanSwapGate(), 4))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldCleanUpSoloSwapAndEnforceDeterministicHardBudget() {
        // AC-049-3: deterministic fake time checks the 120 s cap; no hardware claim is made.
        SoloVulkanSwapGate gate = new SoloVulkanSwapGate();
        AtomicLong nanos = new AtomicLong();
        SynthesisCoordinator coordinator =
                new SynthesisCoordinator(
                        HardwareProfile.SOLO_VULKAN, gate, 1, Duration.ofSeconds(120), nanos::get);
        assertThat(SynthesisCoordinator.TYPICAL_TIME_TO_SOAP_MS).isEqualTo(70_000);
        assertThat(SynthesisCoordinator.HARD_TIME_TO_SOAP_MS).isEqualTo(120_000);

        assertThatThrownBy(() ->
                        coordinator.execute(() -> {
                            nanos.addAndGet(Duration.ofSeconds(121).toNanos());
                            return "late";
                        }))
                .isInstanceOf(SynthesisTimeoutException.class);
        assertThat(gate.isHeavyEngineResident()).isFalse();

        assertThatThrownBy(() ->
                        coordinator.execute(() -> {
                            throw new IllegalStateException("fake failure");
                        }))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gate.isHeavyEngineResident()).isFalse();
    }

    private static Future<?> submitRoom(
            ExecutorService executor,
            SynthesisCoordinator coordinator,
            int roomId,
            List<Integer> order,
            CountDownLatch release) {
        return executor.submit(() ->
                coordinator.executeForRoom(
                        roomId,
                        () -> {
                            order.add(roomId);
                            await(release);
                            return roomId;
                        }));
    }

    private static Future<?> submitHybrid(
            ExecutorService executor,
            SynthesisCoordinator coordinator,
            int roomId,
            AtomicInteger active,
            AtomicInteger maximum,
            CountDownLatch release) {
        return executor.submit(() ->
                coordinator.executeForRoom(
                        roomId,
                        () -> {
                            int current = active.incrementAndGet();
                            maximum.accumulateAndGet(current, Math::max);
                            await(release);
                            active.decrementAndGet();
                            return roomId;
                        }));
    }

    private static void await(CountDownLatch latch) {
        try {
            latch.await();
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(exception);
        }
    }

    private static void awaitUntil(BooleanSupplier condition) throws InterruptedException {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(2);
        while (!condition.getAsBoolean()) {
            if (System.nanoTime() > deadline) {
                throw new AssertionError("Condition was not met within two seconds");
            }
            Thread.sleep(5);
        }
    }
}
