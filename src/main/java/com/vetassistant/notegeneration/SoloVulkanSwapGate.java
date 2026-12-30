package com.vetassistant.notegeneration;

import java.util.concurrent.CancellationException;

/** Serializes the solo-Vulkan heavy-engine swap and guarantees lease cleanup. */
public final class SoloVulkanSwapGate {
    private boolean heavyEngineResident;

    public synchronized EngineLease acquire() {
        while (heavyEngineResident) {
            try {
                wait();
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                throw new CancellationException("Solo-Vulkan swap interrupted");
            }
        }
        heavyEngineResident = true;
        return new EngineLease(this);
    }

    public synchronized boolean isHeavyEngineResident() {
        return heavyEngineResident;
    }

    private synchronized void release() {
        heavyEngineResident = false;
        notifyAll();
    }

    public static final class EngineLease implements AutoCloseable {
        private final SoloVulkanSwapGate gate;
        private volatile boolean closed;

        private EngineLease(SoloVulkanSwapGate gate) {
            this.gate = gate;
        }

        @Override
        public void close() {
            if (!closed) {
                synchronized (this) {
                    if (!closed) {
                        closed = true;
                        gate.release();
                    }
                }
            }
        }

        public boolean isClosed() {
            return closed;
        }
    }
}
