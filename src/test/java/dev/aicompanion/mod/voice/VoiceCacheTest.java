package dev.aicompanion.mod.voice;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class VoiceCacheTest {
    @Test void testCacheHitMiss() {
        VoiceCache cache = new VoiceCache();
        cache.cacheVoice("hello", new byte[] {1, 2});
        assertTrue(cache.getCachedVoice("hello").isPresent());
        assertTrue(cache.getCachedVoice("missing").isEmpty());
    }

    @Test void testCacheEviction() {
        VoiceCache cache = new VoiceCache();
        for (int i = 0; i < 51; i++) {
            cache.cacheVoice("k" + i, new byte[] {(byte) i});
        }
        assertEquals(50, cache.size());
    }

    @Test void testCacheClear() {
        VoiceCache cache = new VoiceCache();
        cache.cacheVoice("hello", new byte[] {1});
        cache.clearCache();
        assertEquals(0, cache.size());
    }
}
