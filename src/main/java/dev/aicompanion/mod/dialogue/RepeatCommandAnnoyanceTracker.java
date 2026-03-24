package dev.aicompanion.mod.dialogue;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

public final class RepeatCommandAnnoyanceTracker {
    static final int ANNOYANCE_THRESHOLD = 3;
    private final ConcurrentMap<UUID, Entry> state = new ConcurrentHashMap<>();

    public int recordCommand(UUID playerUuid, String intent) {
        if (playerUuid == null || intent == null || intent.isBlank()) return 0;
        Entry previous = this.state.get(playerUuid);
        int count = previous != null && previous.intent().equals(intent) ? previous.count() + 1 : 1;
        this.state.put(playerUuid, new Entry(intent, count));
        return count;
    }

    public boolean isAnnoyed(UUID playerUuid) {
        Entry entry = this.state.get(playerUuid);
        return entry != null && entry.count() >= ANNOYANCE_THRESHOLD;
    }

    public void reset(UUID playerUuid) {
        if (playerUuid != null) this.state.remove(playerUuid);
    }

    private record Entry(String intent, int count) {
    }
}
