package dev.aicompanion.mod.dialogue;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

public final class RepeatRequestDetector {
    private static final long DEFAULT_WINDOW_MS = 30_000L;

    private final ConcurrentMap<UUID, Entry> lastRequestByPlayer = new ConcurrentHashMap<>();

    public void record(UUID playerUuid, String subaction, long nowMs) {
        if (playerUuid == null || subaction == null || subaction.isBlank()) {
            return;
        }
        Entry previous = this.lastRequestByPlayer.get(playerUuid);
        if (previous != null && previous.subaction().equals(subaction) && nowMs >= previous.recordedAtMs() && nowMs - previous.recordedAtMs() <= DEFAULT_WINDOW_MS) {
            this.lastRequestByPlayer.put(playerUuid, new Entry(subaction, nowMs, previous.count() + 1));
            return;
        }
        this.lastRequestByPlayer.put(playerUuid, new Entry(subaction, nowMs, 1));
    }

    public int getConsecutiveCount(UUID playerUuid, String subaction, long nowMs, long windowMs) {
        if (playerUuid == null || subaction == null || subaction.isBlank()) {
            return 0;
        }
        Entry entry = this.lastRequestByPlayer.get(playerUuid);
        if (entry == null || !entry.subaction().equals(subaction) || nowMs < entry.recordedAtMs() || nowMs - entry.recordedAtMs() > windowMs) {
            return 0;
        }
        return entry.count();
    }

    public boolean shouldRequestConfirmation(UUID playerUuid, String subaction, long nowMs) {
        int count = getConsecutiveCount(playerUuid, subaction, nowMs, DEFAULT_WINDOW_MS);
        return count == 1;
    }

    private record Entry(String subaction, long recordedAtMs, int count) {
    }
}
