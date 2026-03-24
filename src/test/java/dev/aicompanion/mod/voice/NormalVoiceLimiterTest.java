package dev.aicompanion.mod.voice;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class NormalVoiceLimiterTest {
    @Test void trimsLongNormalText() { assertTrue(NormalVoiceLimiter.limitForNormal("x".repeat(100)).length() <= 72); }
    @Test void keepsShortNormalText() { assertEquals("hello", NormalVoiceLimiter.limitForNormal("hello")); }
    @Test void keepsExactlySeventyTwo() { assertEquals(72, NormalVoiceLimiter.limitForNormal("x".repeat(72)).length()); }
}
