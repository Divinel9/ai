package dev.aicompanion.mod.dialogue;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

/**
 * LRU cache for LLM responses keyed by (intent_hash + context_hash).
 * TTL: 5 minutes for identical queries. Max 100 cached entries.
 * Tracks cache hit/miss statistics.
 */
public final class LlmResponseCache {
    private static final int MAX_ENTRIES = 100;
    private static final long TTL_MILLIS = 5 * 60 * 1000L; // 5 minutes

    private final AtomicLong hits = new AtomicLong();
    private final AtomicLong misses = new AtomicLong();

    private final LinkedHashMap<String, CachedEntry> cache = new LinkedHashMap<>(MAX_ENTRIES + 1, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, CachedEntry> eldest) {
            return size() > MAX_ENTRIES;
        }
    };

    /**
     * Lookup by player message and emotion state (legacy key format).
     */
    public synchronized Optional<DialogueIntent> get(String playerMessage, String emotionState) {
        return getByKey(buildKey(playerMessage, emotionState));
    }

    /**
     * Lookup by intent hash and context hash.
     */
    public synchronized Optional<DialogueIntent> get(int intentHash, int contextHash) {
        return getByKey(buildCompositeKey(intentHash, contextHash));
    }

    /**
     * Store using player message and emotion state (legacy key format).
     */
    public synchronized void put(String playerMessage, String emotionState, DialogueIntent intent) {
        putByKey(buildKey(playerMessage, emotionState), intent);
    }

    /**
     * Store using intent hash and context hash.
     */
    public synchronized void put(int intentHash, int contextHash, DialogueIntent intent) {
        putByKey(buildCompositeKey(intentHash, contextHash), intent);
    }

    public synchronized void clear() {
        cache.clear();
        hits.set(0L);
        misses.set(0L);
    }

    public synchronized int size() {
        return cache.size();
    }

    public long getHits() {
        return hits.get();
    }

    public long getMisses() {
        return misses.get();
    }

    public double getHitRate() {
        long total = hits.get() + misses.get();
        return total == 0 ? 0.0D : (double) hits.get() / total;
    }

    public String getStatsSummary() {
        return String.format("cache[size=%d, hits=%d, misses=%d, hitRate=%.1f%%]",
            size(), hits.get(), misses.get(), getHitRate() * 100.0D);
    }

    // ---- internal ----

    private Optional<DialogueIntent> getByKey(String key) {
        CachedEntry entry = cache.get(key);
        if (entry == null) {
            misses.incrementAndGet();
            return Optional.empty();
        }
        if (System.currentTimeMillis() - entry.createdAt > TTL_MILLIS) {
            cache.remove(key);
            misses.incrementAndGet();
            return Optional.empty();
        }
        hits.incrementAndGet();
        return Optional.of(entry.intent);
    }

    private void putByKey(String key, DialogueIntent intent) {
        if (intent == null) {
            return;
        }
        cache.put(key, new CachedEntry(intent, System.currentTimeMillis()));
    }

    private static String buildKey(String playerMessage, String emotionState) {
        String normalizedMessage = playerMessage == null ? "" : playerMessage.trim().toLowerCase(Locale.ROOT);
        String normalizedEmotion = emotionState == null ? "calm" : emotionState.trim().toLowerCase(Locale.ROOT);
        return normalizedMessage + "|" + normalizedEmotion;
    }

    private static String buildCompositeKey(int intentHash, int contextHash) {
        return intentHash + ":" + contextHash;
    }

    private record CachedEntry(DialogueIntent intent, long createdAt) {}
}
