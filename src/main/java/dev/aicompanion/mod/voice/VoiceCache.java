package dev.aicompanion.mod.voice;

import dev.aicompanion.mod.ai.emotion.EmotionState;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

public final class VoiceCache {
    static final int MAX_CACHE_SIZE = 50;
    static final long CACHE_TTL_MINUTES = 30L;
    static final int MAX_CACHE_ENTRIES = 100;
    static final long CACHE_EXPIRE_TICKS = 72000L;

    private final LinkedHashMap<String, CacheEntry> cache = new LinkedHashMap<>(16, 0.75F, true);

    public void cacheVoice(String text, byte[] audioData) {
        if (text == null || text.isBlank() || audioData == null) {
            return;
        }
        this.cache.put(text, new CacheEntry(audioData.clone(), Instant.now(), 0L));
        while (this.cache.size() > MAX_CACHE_SIZE) {
            evictOldest();
        }
    }

    public Optional<byte[]> getCachedVoice(String text) {
        CacheEntry entry = this.cache.get(text);
        if (entry == null) {
            VoiceRuntimeDiagnostics.INSTANCE.recordCacheMiss();
            return Optional.empty();
        }
        if (Duration.between(entry.createdAt(), Instant.now()).toMinutes() > CACHE_TTL_MINUTES) {
            this.cache.remove(text);
            VoiceRuntimeDiagnostics.INSTANCE.recordCacheMiss();
            return Optional.empty();
        }
        VoiceRuntimeDiagnostics.INSTANCE.recordCacheHit();
        return Optional.of(entry.audioData().clone());
    }

    public void cacheAudio(String text, EmotionState emotion, byte[] audioData, long currentTick) {
        if (text == null || text.isBlank() || audioData == null) {
            return;
        }
        this.cache.put(buildKey(text, emotion), new CacheEntry(audioData.clone(), Instant.now(), currentTick));
        while (this.cache.size() > MAX_CACHE_SIZE) {
            evictOldest();
        }
    }

    public Optional<byte[]> getCachedAudio(String text, EmotionState emotion) {
        if (text == null || text.isBlank()) {
            VoiceRuntimeDiagnostics.INSTANCE.recordCacheMiss();
            return Optional.empty();
        }
        CacheEntry entry = this.cache.get(buildKey(text, emotion));
        if (entry == null) {
            VoiceRuntimeDiagnostics.INSTANCE.recordCacheMiss();
            return Optional.empty();
        }
        VoiceRuntimeDiagnostics.INSTANCE.recordCacheHit();
        return Optional.of(entry.audioData().clone());
    }

    public void evictOldest() {
        if (this.cache.isEmpty()) {
            return;
        }
        String oldest = this.cache.keySet().iterator().next();
        this.cache.remove(oldest);
    }

    public void clearCache() {
        this.cache.clear();
    }

    public void invalidateExpired(long currentTick) {
        this.cache.entrySet().removeIf(entry -> entry.getValue().createdTick() > 0L && currentTick - entry.getValue().createdTick() >= CACHE_EXPIRE_TICKS);
    }

    public int size() {
        return this.cache.size();
    }

    Map<String, CacheEntry> entries() {
        return Map.copyOf(this.cache);
    }

    private String buildKey(String text, EmotionState emotion) {
        EmotionState resolvedEmotion = emotion == null ? EmotionState.CALM : emotion;
        return resolvedEmotion.name() + "|" + text;
    }

    record CacheEntry(byte[] audioData, Instant createdAt, long createdTick) {
    }
}
