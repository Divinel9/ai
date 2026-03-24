package dev.aicompanion.mod.memory;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class MemoryAccessTracker {
    public static final int MAX_ACCESS_RECORDS = 1000;
    public static final int MAX_TRACKED_EVENTS = 2048;
    public static final int FREQUENT_ACCESS_THRESHOLD = 5;

    private final Map<String, AccessStat> accesses = new LinkedHashMap<>();

    public void recordAccess(String memoryId, long tick) {
        if (memoryId == null || memoryId.isBlank()) {
            return;
        }
        this.accesses.compute(memoryId, (key, existing) -> existing == null
            ? new AccessStat(1, tick)
            : new AccessStat(existing.count + 1, tick));
        while (this.accesses.size() > MAX_TRACKED_EVENTS) {
            String oldest = this.accesses.keySet().iterator().next();
            this.accesses.remove(oldest);
        }
    }

    public List<String> getFrequentlyAccessed(int topN) {
        if (topN <= 0) {
            return List.of();
        }
        return this.accesses.entrySet().stream()
            .filter(entry -> entry.getValue().count >= FREQUENT_ACCESS_THRESHOLD)
            .sorted(Comparator
                .comparingInt((Map.Entry<String, AccessStat> entry) -> entry.getValue().count)
                .reversed()
                .thenComparingLong(entry -> entry.getValue().lastTick).reversed())
            .limit(topN)
            .map(Map.Entry::getKey)
            .toList();
    }

    public int accessCount(String memoryId) {
        return this.accesses.getOrDefault(memoryId, new AccessStat(0, 0L)).count;
    }

    public int getAccessCount(String eventId) {
        return accessCount(eventId);
    }

    public void clear() {
        this.accesses.clear();
    }

    private record AccessStat(int count, long lastTick) {
    }
}
