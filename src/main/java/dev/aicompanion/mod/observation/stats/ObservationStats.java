package dev.aicompanion.mod.observation.stats;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class ObservationStats {
    private static final int RUN_INTERVAL = 60;
    private static final int CACHE_VALID_TICKS = 60;
    private final Map<String, Integer> counts = new LinkedHashMap<>();
    private long lastStatsTick = Long.MIN_VALUE;

    public void record(String type) {
        if (type == null || type.isBlank()) {
            return;
        }
        this.counts.merge(type, 1, Integer::sum);
    }

    public Map<String, Integer> getStats() {
        return Map.copyOf(this.counts);
    }

    public List<String> getMostFrequent(int topN) {
        return this.counts.entrySet().stream()
            .sorted(Map.Entry.<String, Integer>comparingByValue().reversed().thenComparing(Map.Entry::getKey))
            .limit(Math.max(0, topN))
            .map(Map.Entry::getKey)
            .toList();
    }

    public boolean shouldRun(long tick) {
        return Math.floorMod(tick, RUN_INTERVAL) == 0L;
    }

    public Map<String, Integer> snapshotIfDue(long tick) {
        if (!shouldRun(tick) && tick - this.lastStatsTick <= CACHE_VALID_TICKS) {
            return getStats();
        }
        this.lastStatsTick = Math.max(0L, tick);
        return getStats();
    }
}
