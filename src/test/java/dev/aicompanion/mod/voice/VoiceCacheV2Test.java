package dev.aicompanion.mod.voice;

import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.ai.emotion.EmotionState;
import org.junit.jupiter.api.Test;

final class VoiceCacheV2Test {
    @Test
    void testCacheHitAndMiss() {
        VoiceCache cache = new VoiceCache();
        cache.cacheAudio("hello", EmotionState.HAPPY, new byte[] {1, 2}, 10L);
        assertTrue(cache.getCachedAudio("hello", EmotionState.HAPPY).isPresent());
        assertTrue(cache.getCachedAudio("hello", EmotionState.SAD).isEmpty());
    }

    @Test
    void testCacheInvalidation() {
        VoiceCache cache = new VoiceCache();
        cache.cacheAudio("hello", EmotionState.HAPPY, new byte[] {1}, 10L);
        cache.invalidateExpired(80_000L);
        assertTrue(cache.getCachedAudio("hello", EmotionState.HAPPY).isEmpty());
    }
}
