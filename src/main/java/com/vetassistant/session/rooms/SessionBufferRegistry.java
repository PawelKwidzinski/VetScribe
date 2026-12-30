package com.vetassistant.session.rooms;

import com.vetassistant.privacy.RamPurgeHelper;
import com.vetassistant.privacy.RamPurgeResult;
import com.vetassistant.privacy.RamPurgeable;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/** Registers and deterministically purges volatile buffers by session. */
public class SessionBufferRegistry {
    private final ConcurrentHashMap<UUID, List<RamPurgeable>> buffers = new ConcurrentHashMap<>();
    private final RamPurgeHelper purgeHelper;

    public SessionBufferRegistry(RamPurgeHelper purgeHelper) {
        this.purgeHelper = purgeHelper;
    }

    public void register(UUID sessionId, RamPurgeable buffer) {
        buffers.computeIfAbsent(sessionId, ignored -> new CopyOnWriteArrayList<>()).add(buffer);
    }

    public RamPurgeResult purge(UUID sessionId) {
        List<RamPurgeable> sessionBuffers = buffers.remove(sessionId);
        if (sessionBuffers == null) {
            return purgeHelper.purge(List.of());
        }
        try {
            return purgeHelper.purge(sessionBuffers);
        } catch (RuntimeException | Error exception) {
            // A failed purge must remain retryable instead of becoming a false empty success.
            buffers.compute(
                    sessionId,
                    (ignored, current) -> {
                        List<RamPurgeable> restored = new CopyOnWriteArrayList<>(sessionBuffers);
                        if (current != null) {
                            restored.addAll(current);
                        }
                        return restored;
                    });
            throw exception;
        }
    }
}
