package dev.aicompanion.mod.affordance;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Pure-logic tests for AffordanceCache.
 * Uses a null AffordanceScorer since cached paths never call it directly.
 */
final class AffordanceCacheTest {

    private AffordanceCache cache;

    @BeforeEach
    void setUp() {
        // AffordanceCache only delegates to scorer in refresh(), which we call manually.
        // The cache never calls scorer internally, so null is safe.
        cache = new AffordanceCache(null);
    }

    // ── Cache miss ───────────────────────────────────────────────────────

    @Test
    void getScoreReturnsDefaultOnCacheMiss() {
        float score = cache.getScore("unknown_skill", 100);
        assertEquals(0.5f, score, 0.001f, "Cache miss should return default 0.5f");
    }

    // ── Cache hit ────────────────────────────────────────────────────────

    @Test
    void refreshThenGetScoreReturnsCachedValue() {
        cache.refresh("goto", 0.9f, 100);

        float score = cache.getScore("goto", 150);
        assertEquals(0.9f, score, 0.001f, "Should return the cached score");
    }

    // ── TTL expiry ───────────────────────────────────────────────────────

    @Test
    void cacheExpiresAfterTtl() {
        cache.refresh("goto", 0.9f, 100);

        // CACHE_TTL_TICKS is 200, so at tick 300 it should be expired
        float score = cache.getScore("goto", 300);
        assertEquals(0.5f, score, 0.001f, "Should return default after TTL expires");
    }

    @Test
    void cacheStillValidJustBeforeTtl() {
        cache.refresh("goto", 0.9f, 100);

        // At tick 299 (199 ticks later, just before 200 TTL) it should still be valid
        float score = cache.getScore("goto", 299);
        assertEquals(0.9f, score, 0.001f, "Should still return cached value just before TTL");
    }

    // ── invalidate ───────────────────────────────────────────────────────

    @Test
    void invalidateClearsAllEntries() {
        cache.refresh("goto", 0.8f, 100);
        cache.refresh("craft", 0.7f, 100);
        assertEquals(2, cache.cacheSize());

        cache.invalidate(200);

        assertEquals(0, cache.cacheSize());
        assertEquals(0.5f, cache.getScore("goto", 200), 0.001f);
        assertEquals(0.5f, cache.getScore("craft", 200), 0.001f);
    }

    // ── invalidateSkill ──────────────────────────────────────────────────

    @Test
    void invalidateSkillClearsSingleEntry() {
        cache.refresh("goto", 0.8f, 100);
        cache.refresh("craft", 0.7f, 100);

        cache.invalidateSkill("goto");

        assertEquals(1, cache.cacheSize());
        assertEquals(0.5f, cache.getScore("goto", 100), 0.001f);
        assertEquals(0.7f, cache.getScore("craft", 100), 0.001f);
    }

    // ── cacheSize ────────────────────────────────────────────────────────

    @Test
    void cacheSizeTracksEntries() {
        assertEquals(0, cache.cacheSize());

        cache.refresh("a", 0.1f, 0);
        assertEquals(1, cache.cacheSize());

        cache.refresh("b", 0.2f, 0);
        assertEquals(2, cache.cacheSize());

        cache.refresh("c", 0.3f, 0);
        assertEquals(3, cache.cacheSize());
    }
}
