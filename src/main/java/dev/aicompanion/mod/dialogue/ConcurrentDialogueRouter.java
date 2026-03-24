package dev.aicompanion.mod.dialogue;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

public final class ConcurrentDialogueRouter {
    static final long SESSION_TIMEOUT_TICKS = 600L;
    public static final int CONCURRENT_QUEUE_MAX = 5;
    public static final long CONCURRENT_TIMEOUT_TICKS = 100L;

    private final ConcurrentMap<UUID, DialogueSession> sessions = new ConcurrentHashMap<>();
    private final ConcurrentMap<String, Deque<QueuedRequest>> queuedRequests = new ConcurrentHashMap<>();

    public DialogueSession getOrCreateSession(UUID playerUuid, long startTick) {
        if (playerUuid == null) {
            return new DialogueSession(new UUID(0L, 0L), startTick, startTick);
        }
        return this.sessions.compute(playerUuid, (ignored, existing) ->
            existing == null ? new DialogueSession(playerUuid, startTick, startTick) : existing.touch(startTick));
    }

    public void removeSession(UUID playerUuid) {
        if (playerUuid != null) {
            this.sessions.remove(playerUuid);
        }
    }

    public void cleanupExpired(long currentTick) {
        this.sessions.entrySet().removeIf(entry -> currentTick - entry.getValue().lastTouchedTick() > SESSION_TIMEOUT_TICKS);
    }

    public int activeSessionCount() {
        return this.sessions.size();
    }

    public void queueConcurrentRequest(String playerUuid, String message, long tick) {
        if (playerUuid == null || message == null || message.isBlank()) {
            return;
        }
        Deque<QueuedRequest> queue = this.queuedRequests.computeIfAbsent(playerUuid, ignored -> new ArrayDeque<>());
        queue.addLast(new QueuedRequest(message, tick));
        while (queue.size() > CONCURRENT_QUEUE_MAX) {
            queue.removeFirst();
        }
    }

    public int queuedRequestCount(String playerUuid) {
        Deque<QueuedRequest> queue = playerUuid == null ? null : this.queuedRequests.get(playerUuid);
        return queue == null ? 0 : queue.size();
    }

    public record DialogueSession(UUID playerUuid, long startTick, long lastTouchedTick) {
        DialogueSession touch(long currentTick) {
            return new DialogueSession(this.playerUuid, this.startTick, currentTick);
        }
    }

    private record QueuedRequest(String message, long tick) {
    }
}
