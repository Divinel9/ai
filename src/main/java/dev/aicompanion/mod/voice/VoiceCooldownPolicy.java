package dev.aicompanion.mod.voice;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

public final class VoiceCooldownPolicy {
    static final long COMBAT_COOLDOWN_MS = 800L;
    static final long ALERT_COOLDOWN_MS = 1000L;
    static final long NORMAL_COOLDOWN_MS = 1600L;
    static final long IDLE_COOLDOWN_MS = 3000L;

    private final ConcurrentMap<UUID, ConcurrentMap<TtsPriorityContext, Long>> lastReplyByPlayer = new ConcurrentHashMap<>();

    public long getCooldownMs(TtsPriorityContext context) {
        return switch (context == null ? TtsPriorityContext.NORMAL : context) {
            case COMBAT -> COMBAT_COOLDOWN_MS;
            case ALERT -> ALERT_COOLDOWN_MS;
            case NORMAL -> NORMAL_COOLDOWN_MS;
            case CASUAL -> IDLE_COOLDOWN_MS;
        };
    }

    public boolean isOnCooldown(UUID playerUuid, TtsPriorityContext context, long currentTimeMs) {
        Long previous = playerUuid == null ? null : repliesFor(playerUuid).get(normalizeContext(context));
        return previous != null && currentTimeMs - previous < getCooldownMs(context);
    }

    public void recordReply(UUID playerUuid, long currentTimeMs) {
        recordReply(playerUuid, TtsPriorityContext.NORMAL, currentTimeMs);
    }

    public void recordReply(UUID playerUuid, TtsPriorityContext context, long currentTimeMs) {
        if (playerUuid == null) {
            return;
        }
        repliesFor(playerUuid).put(normalizeContext(context), currentTimeMs);
    }

    private ConcurrentMap<TtsPriorityContext, Long> repliesFor(UUID playerUuid) {
        return this.lastReplyByPlayer.computeIfAbsent(playerUuid, ignored -> new ConcurrentHashMap<>());
    }

    private TtsPriorityContext normalizeContext(TtsPriorityContext context) {
        return context == null ? TtsPriorityContext.NORMAL : context;
    }
}
