package dev.aicompanion.mod.voice;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

public final class VoiceInputSession {
    private final ConcurrentMap<UUID, Long> startedAtByPlayer = new ConcurrentHashMap<>();

    public void start(UUID playerUuid, long nowMs) {
        if (playerUuid == null || nowMs < 0L) {
            return;
        }
        this.startedAtByPlayer.putIfAbsent(playerUuid, nowMs);
    }

    public boolean complete(UUID playerUuid, long nowMs) {
        if (playerUuid == null) {
            return false;
        }
        Long startedAt = this.startedAtByPlayer.remove(playerUuid);
        return startedAt != null && nowMs >= startedAt;
    }

    public boolean isTimedOut(UUID playerUuid, long nowMs, long timeoutMs) {
        if (playerUuid == null) {
            return false;
        }
        Long startedAt = this.startedAtByPlayer.get(playerUuid);
        if (startedAt == null || nowMs < startedAt) {
            return false;
        }
        return nowMs - startedAt > Math.max(0L, timeoutMs);
    }
}
