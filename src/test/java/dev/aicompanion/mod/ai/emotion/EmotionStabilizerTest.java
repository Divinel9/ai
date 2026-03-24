package dev.aicompanion.mod.ai.emotion;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class EmotionStabilizerTest {
    @Test void testCalmMinDuration() {
        EmotionStabilizer stabilizer = new EmotionStabilizer();
        assertFalse(stabilizer.enforceCalmMinDuration(30L));
        assertTrue(stabilizer.enforceCalmMinDuration(60L));
    }
}
