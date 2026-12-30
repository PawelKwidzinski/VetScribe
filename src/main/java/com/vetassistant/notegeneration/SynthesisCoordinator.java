package com.vetassistant.notegeneration;

import com.vetassistant.config.tls.HardwareProfile;
import com.vetassistant.session.rooms.RoomContext;
import com.vetassistant.session.rooms.RoomContextRegistry;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.TreeSet;
import java.util.concurrent.CancellationException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.LongSupplier;
import java.util.function.Supplier;
import org.springframework.beans.factory.annotation.Autowired;

/** Profile-aware FIFO synthesis coordination and solo-Vulkan cleanup. */
public final class SynthesisCoordinator {
    public static final long TYPICAL_TIME_TO_SOAP_MS = 70_000L;
    public static final long HARD_TIME_TO_SOAP_MS = 120_000L;

    private final HardwareProfile profile;
    private final SoloVulkanSwapGate swapGate;
    private final int parallelSlots;
    private final Duration hardTimeToSoap;
    private final LongSupplier nanoTime;

    private final ReentrantLock stateLock = new ReentrantLock(true);
    private final Condition stateChanged = stateLock.newCondition();
    private final TreeSet<Long> unfinishedTickets = new TreeSet<>();
    private final Map<Integer, TreeSet<Long>> roomTickets = new HashMap<>();
    private final ThreadLocal<Integer> roomContext = new ThreadLocal<>();
    private long nextTicket = 1;
    private long nextToStart = 1;
    private int activeCount;
    private volatile boolean cancellationRequested;
    private volatile SoloVulkanSwapGate.EngineLease activeLease;
    private volatile RoomContextRegistry roomContexts;

    public SynthesisCoordinator(HardwareProfile profile, SoloVulkanSwapGate swapGate) {
        this(profile, swapGate, profile.getMaxParallel());
    }

    public SynthesisCoordinator(
            HardwareProfile profile, SoloVulkanSwapGate swapGate, int parallelSlots) {
        this(
                profile,
                swapGate,
                parallelSlots,
                Duration.ofMillis(HARD_TIME_TO_SOAP_MS),
                System::nanoTime);
    }

    /** Constructor with injectable time for deterministic budget tests. */
    public SynthesisCoordinator(
            HardwareProfile profile,
            SoloVulkanSwapGate swapGate,
            int parallelSlots,
            Duration hardTimeToSoap,
            LongSupplier nanoTime) {
        this.profile = Objects.requireNonNull(profile, "profile");
        this.swapGate = Objects.requireNonNull(swapGate, "swapGate");
        if (parallelSlots < profile.getMinParallel() || parallelSlots > profile.getMaxParallel()) {
            throw new IllegalArgumentException("Parallel slots exceed hardware profile ceilings");
        }
        this.parallelSlots = parallelSlots;
        this.hardTimeToSoap = Objects.requireNonNull(hardTimeToSoap, "hardTimeToSoap");
        if (hardTimeToSoap.isZero() || hardTimeToSoap.isNegative()) {
            throw new IllegalArgumentException("hardTimeToSoap must be positive");
        }
        this.nanoTime = Objects.requireNonNull(nanoTime, "nanoTime");
    }

    /** Spring setter injection also works for coordinators created by the existing @Bean method. */
    @Autowired(required = false)
    public void setRoomContextRegistry(RoomContextRegistry roomContexts) {
        this.roomContexts = roomContexts;
    }

    public <T> T execute(Supplier<T> synthesis) {
        Objects.requireNonNull(synthesis, "synthesis");
        // A room-aware outer execution marks its thread local; the nested service call must not
        // acquire the same non-reentrant synthesis slot a second time.
        if (roomContext.get() != null) {
            return synthesis.get();
        }
        return executeCoordinated(RoomSynthesisContext.currentRoom(), synthesis);
    }

    /** Runs one room's synthesis while publishing its stable 1-based FIFO queue position. */
    public <T> T executeForRoom(int roomId, Supplier<T> synthesis) {
        RoomContextRegistry.validateRoomId(roomId);
        Objects.requireNonNull(synthesis, "synthesis");
        if (roomContext.get() != null || RoomSynthesisContext.currentRoom() != null) {
            return synthesis.get();
        }
        roomContext.set(roomId);
        try {
            return executeCoordinated(roomId, synthesis);
        } finally {
            roomContext.remove();
        }
    }

    public void cancel() {
        stateLock.lock();
        try {
            cancellationRequested = true;
            stateChanged.signalAll();
        } finally {
            stateLock.unlock();
        }
        SoloVulkanSwapGate.EngineLease lease = activeLease;
        if (lease != null) {
            lease.close();
        }
    }

    public int parallelSlots() {
        return parallelSlots;
    }

    public int activeSynthesisCount() {
        stateLock.lock();
        try {
            return activeCount;
        } finally {
            stateLock.unlock();
        }
    }

    /** Returns null after the room's last unfinished synthesis ticket has completed. */
    public Integer queuePosition(int roomId) {
        RoomContextRegistry.validateRoomId(roomId);
        stateLock.lock();
        try {
            return queuePositionLocked(roomId);
        } finally {
            stateLock.unlock();
        }
    }

    private <T> T executeCoordinated(Integer roomId, Supplier<T> synthesis) {
        long started = nanoTime.getAsLong();
        long ticket;
        stateLock.lock();
        try {
            skipCancelledTicketsLocked();
            ticket = nextTicket++;
            unfinishedTickets.add(ticket);
            if (roomId != null) {
                roomTickets.computeIfAbsent(roomId, ignored -> new TreeSet<>()).add(ticket);
            }
            publishQueuePositionsLocked();
            try {
                while (!canStartLocked(ticket)) {
                    throwIfCancelled();
                    long elapsed = nanoTime.getAsLong() - started;
                    long remaining = hardTimeToSoap.toNanos() - elapsed;
                    checkBudget(started);
                    stateChanged.await(Math.max(1L, remaining), TimeUnit.NANOSECONDS);
                    skipCancelledTicketsLocked();
                }
                throwIfCancelled();
                checkBudget(started);
                nextToStart = ticket + 1;
                activeCount++;
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                removeTicketLocked(ticket, roomId);
                stateChanged.signalAll();
                throw new CancellationException("Synthesis interrupted");
            } catch (RuntimeException | Error exception) {
                removeTicketLocked(ticket, roomId);
                stateChanged.signalAll();
                publishQueuePositionsLocked();
                throw exception;
            }
        } finally {
            stateLock.unlock();
        }

        SoloVulkanSwapGate.EngineLease lease = null;
        try {
            if (profile == HardwareProfile.SOLO_VULKAN) {
                lease = swapGate.acquire();
                activeLease = lease;
            }
            throwIfCancelled();
            T result = synthesis.get();
            checkBudget(started);
            return result;
        } finally {
            if (lease != null) {
                lease.close();
            }
            activeLease = null;
            stateLock.lock();
            try {
                activeCount--;
                removeTicketLocked(ticket, roomId);
                if (unfinishedTickets.isEmpty()) {
                    cancellationRequested = false;
                }
                stateChanged.signalAll();
                publishQueuePositionsLocked();
            } finally {
                stateLock.unlock();
            }
        }
    }

    private boolean canStartLocked(long ticket) {
        skipCancelledTicketsLocked();
        return ticket == nextToStart && activeCount < parallelSlots;
    }

    private void skipCancelledTicketsLocked() {
        while (!unfinishedTickets.contains(nextToStart) && nextToStart < nextTicket) {
            nextToStart++;
        }
    }

    private void removeTicketLocked(long ticket, Integer roomId) {
        unfinishedTickets.remove(ticket);
        if (roomId != null) {
            TreeSet<Long> tickets = roomTickets.get(roomId);
            if (tickets != null) {
                tickets.remove(ticket);
                if (tickets.isEmpty()) {
                    roomTickets.remove(roomId);
                }
            }
        }
        skipCancelledTicketsLocked();
    }

    private Integer queuePositionLocked(int roomId) {
        TreeSet<Long> tickets = roomTickets.get(roomId);
        if (tickets == null || tickets.isEmpty()) {
            return null;
        }
        long ticket = tickets.first();
        return 1 + unfinishedTickets.headSet(ticket, false).size();
    }

    private void publishQueuePositionsLocked() {
        RoomContextRegistry registry = roomContexts;
        if (registry == null) {
            return;
        }
        for (int roomId = 1; roomId <= 3; roomId++) {
            final int currentRoomId = roomId;
            Integer position = queuePositionLocked(roomId);
            registry.update(
                    roomId,
                    context ->
                            new RoomContext(
                                    currentRoomId,
                                    context.activeSessionId(),
                                    position,
                                    context.tabLeaseToken(),
                                    context.tabLocked()));
        }
    }

    private void throwIfCancelled() {
        if (cancellationRequested) {
            throw new CancellationException("Synthesis cancelled or revoked");
        }
    }

    private void checkBudget(long started) {
        long elapsed = nanoTime.getAsLong() - started;
        if (elapsed < 0) {
            elapsed = 0;
        }
        long budgetNanos = hardTimeToSoap.toNanos();
        if (elapsed > budgetNanos) {
            throw new SynthesisTimeoutException(elapsed / 1_000_000L, hardTimeToSoap.toMillis());
        }
    }
}
