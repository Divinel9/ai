package dev.aicompanion.mod.ai.emotion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class EmotionDebugLoggerTest {
    @Test
    void testTransitionLogging() {
        EmotionDebugLogger logger = new EmotionDebugLogger();
        logger.logTransition(EmotionState.CALM, EmotionState.ALERT, "combat.start", 8.0D);
        assertEquals(1, logger.getEntries().size());
    }

    @Test
    void testDebugReport() {
        EmotionDebugLogger logger = new EmotionDebugLogger();
        logger.logTransition(EmotionState.CALM, EmotionState.ALERT, "combat.start", 8.0D);
        assertTrue(logger.generateDebugReport().contains("emotion.debug"));
    }
}
