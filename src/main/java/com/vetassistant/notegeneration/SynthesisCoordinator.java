package com.vetassistant.notegeneration;

import com.vetassistant.config.tls.HardwareProfile;
import java.util.Objects;
import java.util.concurrent.CancellationException;
import java.util.concurrent.Semaphore;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Supplier;

/** Profile-aware FIFO synthesis coordination and solo-Vulkan cleanup. */
public final class SynthesisCoordinator {
    private final HardwareProfile profile;
    private final SoloVulkanSwapGate swapGate;
    private final ReentrantLock fifoLock = new ReentrantLock(true);
    private final Semaphore hybridSlots;
    private volatile SoloVulkanSwapGate.EngineLease activeLease;
    private volatile boolean cancellationRequested;

    public SynthesisCoordinator(HardwareProfile profile, SoloVulkanSwapGate swapGate) {
        this(profile, swapGate, profile.getMaxParallel());
    }

    public SynthesisCoordinator(
            HardwareProfile profile, SoloVulkanSwapGate swapGate, int parallelSlots) {
        this.profile = Objects.requireNonNull(profile, "profile");
        this.swapGate = Objects.requireNonNull(swapGate, "swapGate");
        if (parallelSlots < profile.getMinParallel() || parallelSlots > profile.getMaxParallel()) {
            throw new IllegalArgumentException("Parallel slots exceed hardware profile ceilings");
        }
        this.hybridSlots = new Semaphore(parallelSlots);
    }

    public <T> T execute(Supplier<T> synthesis) {
        Objects.requireNonNull(synthesis, "synthesis");
        if (profile == HardwareProfile.RTX_HYBRID) {
            return executeHybrid(synthesis);
        }
        return executeSequential(synthesis);
    }

    public void cancel() {
        cancellationRequested = true;
        SoloVulkanSwapGate.EngineLease lease = activeLease;
        if (lease != null) {
            lease.close();
        }
    }

    private <T> T executeHybrid(Supplier<T> synthesis) {
        hybridSlots.acquireUninterruptibly();
        try {
            throwIfCancelled();
            return synthesis.get();
        } finally {
            hybridSlots.release();
            cancellationRequested = false;
        }
    }

    private <T> T executeSequential(Supplier<T> synthesis) {
        fifoLock.lock();
        SoloVulkanSwapGate.EngineLease lease = null;
        try {
            throwIfCancelled();
            if (profile == HardwareProfile.SOLO_VULKAN) {
                lease = swapGate.acquire();
                activeLease = lease;
                throwIfCancelled();
            }
            return synthesis.get();
        } finally {
            if (lease != null) {
                lease.close();
            }
            activeLease = null;
            cancellationRequested = false;
            fifoLock.unlock();
        }
    }

    private void throwIfCancelled() {
        if (cancellationRequested) {
            throw new CancellationException("Synthesis cancelled or revoked");
        }
    }
}
