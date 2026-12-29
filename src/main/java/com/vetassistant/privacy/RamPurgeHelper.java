package com.vetassistant.privacy;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.TimeUnit;

/** Clears volatile buffers in a stable order and measures the purge. */
public class RamPurgeHelper {
    public RamPurgeResult purge(List<? extends RamPurgeable> buffers) {
        Objects.requireNonNull(buffers, "buffers");
        long started = System.nanoTime();
        for (RamPurgeable buffer : buffers) {
            buffer.clear();
        }
        long purgeLatencyMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - started);
        return new RamPurgeResult(purgeLatencyMs, Instant.now());
    }
}
