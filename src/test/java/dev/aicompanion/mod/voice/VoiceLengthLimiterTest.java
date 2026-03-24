package dev.aicompanion.mod.voice;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class VoiceLengthLimiterTest {
    @Test void testCombatLimit() {
        assertEquals(20, new VoiceLengthLimiter().getMaxChars(true));
    }

    @Test void testNormalLimit() {
        assertEquals(72, new VoiceLengthLimiter().getMaxChars(false));
    }
}
