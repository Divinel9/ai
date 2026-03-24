package dev.aicompanion.mod.agent;

import dev.aicompanion.mod.AiCompanionMod;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Thread-safe agent session management.
 *
 * <p>Centralizes lifecycle management for agent sessions, in-flight LLM requests,
 * and activity tracking. All public methods are safe to call from any thread.</p>
 */
public final class AgentSessionManager {

    private static final long SESSION_TIMEOUT_MS = 60_000L;

    private final ConcurrentHashMap<UUID, AgentSession> sessions = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<UUID, CompletableFuture<Void>> inFlight = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<UUID, String> lastTaskResults = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<UUID, Long> lastActivityTime = new ConcurrentHashMap<>();

    /**
     * Gets or creates a session for the given companion.
     */
    public AgentSession getOrCreate(UUID companionId) {
        touchActivity(companionId);
        return this.sessions.computeIfAbsent(companionId, k -> new AgentSession());
    }

    /**
     * Gets an existing session, or null if none exists.
     */
    public AgentSession get(UUID companionId) {
        return this.sessions.get(companionId);
    }

    /**
     * Records activity for the companion (prevents session timeout).
     */
    public void touchActivity(UUID companionId) {
        this.lastActivityTime.put(companionId, System.currentTimeMillis());
    }

    /**
     * Cancels any in-flight LLM request for the companion.
     */
    public void cancelInFlight(UUID companionId) {
        CompletableFuture<Void> existing = this.inFlight.get(companionId);
        if (existing != null && !existing.isDone()) {
            existing.cancel(true);
        }
    }

    /**
     * Registers an in-flight future and auto-removes it on completion.
     */
    public void registerInFlight(UUID companionId, CompletableFuture<Void> future) {
        this.inFlight.put(companionId, future);
        future.whenComplete((v, t) -> this.inFlight.remove(companionId, future));
    }

    /**
     * Gets the last task result for context building.
     */
    public String getLastTaskResult(UUID companionId) {
        return this.lastTaskResults.getOrDefault(companionId, null);
    }

    /**
     * Stores a task result for the next session context.
     */
    public void setLastTaskResult(UUID companionId, String result) {
        if (result != null) {
            this.lastTaskResults.put(companionId, result);
        }
    }

    /**
     * Cleans up sessions that have been inactive longer than the timeout.
     */
    public void cleanupStaleSessions() {
        long now = System.currentTimeMillis();
        List<UUID> stale = new ArrayList<>();
        this.lastActivityTime.forEach((id, lastActive) -> {
            if (now - lastActive > SESSION_TIMEOUT_MS) {
                stale.add(id);
            }
        });
        for (UUID id : stale) {
            this.sessions.remove(id);
            this.lastTaskResults.remove(id);
            this.lastActivityTime.remove(id);
            CompletableFuture<Void> flight = this.inFlight.remove(id);
            if (flight != null && !flight.isDone()) {
                flight.cancel(true);
            }
            AiCompanionMod.LOGGER.debug("AgentSessionManager: stale session cleaned ({})", id);
        }
    }

    /**
     * Removes all sessions (e.g., on server shutdown).
     */
    public void clear() {
        this.inFlight.values().forEach(f -> f.cancel(true));
        this.sessions.clear();
        this.inFlight.clear();
        this.lastTaskResults.clear();
        this.lastActivityTime.clear();
    }

    /**
     * Returns the number of active sessions.
     */
    public int activeSessionCount() {
        return this.sessions.size();
    }
}
