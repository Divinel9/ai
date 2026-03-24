package dev.aicompanion.mod.task.cache;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

public final class TaskResultCache {
    public static final int MAX_CACHE_SIZE = 100;
    public static final int EVICTION_BATCH_SIZE = 20;
    public static final int TTL_TICKS = 2400;
    public static final double HIT_PRIORITY_BOOST = 0.1D;
    private final LinkedHashMap<String, CacheEntry> entries = new LinkedHashMap<>();

    public synchronized void put(String key, String result, long tick) {
        if (key == null || key.isBlank() || result == null) {
            return;
        }
        cleanup(Math.max(0L, tick));
        this.entries.remove(key);
        this.entries.put(key, new CacheEntry(result, Math.max(0L, tick)));
        evictOverflow();
    }

    public synchronized Optional<String> get(String key, long tick) {
        CacheEntry entry = this.entries.get(key);
        if (entry == null) {
            return Optional.empty();
        }
        if (tick - entry.tick() > TTL_TICKS) {
            this.entries.remove(key);
            return Optional.empty();
        }
        this.entries.remove(key);
        this.entries.put(key, entry);
        return Optional.of(entry.result());
    }

    public double priorityBoost(String key, long tick) {
        return get(key, tick).isPresent() ? HIT_PRIORITY_BOOST : 0.0D;
    }

    public synchronized int cleanup(long tick) {
        int before = this.entries.size();
        this.entries.entrySet().removeIf(entry -> Math.max(0L, tick) - entry.getValue().tick() > TTL_TICKS);
        return Math.max(0, before - this.entries.size());
    }

    public synchronized int size() {
        return this.entries.size();
    }

    private void evictOverflow() {
        int removed = 0;
        while (this.entries.size() > MAX_CACHE_SIZE && removed < EVICTION_BATCH_SIZE) {
            String oldest = this.entries.keySet().iterator().next();
            this.entries.remove(oldest);
            removed++;
        }
        while (this.entries.size() > MAX_CACHE_SIZE) {
            String oldest = this.entries.keySet().iterator().next();
            this.entries.remove(oldest);
        }
    }

    private record CacheEntry(String result, long tick) {
    }
}
