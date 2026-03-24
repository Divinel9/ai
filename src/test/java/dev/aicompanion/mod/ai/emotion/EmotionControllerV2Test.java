package dev.aicompanion.mod.ai.emotion;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class EmotionControllerV2Test {
    @Test
    void testEmotionEngineV2Tick() {
        EmotionController controller = new EmotionController();
        assertTrue(controller.tickEmotionEngineV2(null, 5L).contains("emotion."));
    }

    @Test
    void testEmotionSystemHealthCheck() {
        EmotionController controller = new EmotionController();
        assertTrue(controller.checkEmotionSystemHealth().contains("emotion.health"));
    }
}
