package dev.aicompanion.mod.dialogue;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Short-lived LRU cache for LLM responses.
 * Keyed on normalized player message + companion emotion state.
 * Max 20 entries, 60 second TTL.
 */
public final class LlmResponseCache {
    private static final int MAX_ENTRIES = 20;
    private static final long TTL_MILLIS = 60_000L;

    private final LinkedHashMap<String, CachedEntry> cache = new LinkedHashMap<>(MAX_ENTRIES + 1, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, CachedEntry> eldest) {
            return size() > MAX_ENTRIES;
        }
    };

    public synchronized Optional<DialogueIntent> get(String playerMessage, String emotionState) {
        String key = buildKey(playerMessage, emotionState);
        CachedEntry entry = cache.get(key);
        if (entry == null) {
            return Optional.empty();
        }
        if (System.currentTimeMillis() - entry.createdAt > TTL_MILLIS) {
            cache.remove(key);
            return Optional.empty();
        }
        return Optional.of(entry.intent);
    }

    public synchronized void put(String playerMessage, String emotionState, DialogueIntent intent) {
        String key = buildKey(playerMessage, emotionState);
        cache.put(key, new CachedEntry(intent, System.currentTimeMillis()));
    }

    public synchronized void clear() {
        cache.clear();
    }

    public synchronized int size() {
        return cache.size();
    }

    private static String buildKey(String playerMessage, String emotionState) {
        String normalizedMessage = playerMessage == null ? "" : playerMessage.trim().toLowerCase(Locale.ROOT);
        String normalizedEmotion = emotionState == null ? "calm" : emotionState.trim().toLowerCase(Locale.ROOT);
        return normalizedMessage + "|" + normalizedEmotion;
    }

    private record CachedEntry(DialogueIntent intent, long createdAt) {}
}
