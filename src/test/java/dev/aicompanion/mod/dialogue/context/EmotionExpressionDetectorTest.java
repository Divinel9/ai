package dev.aicompanion.mod.dialogue.context;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.ai.emotion.EmotionState;
import org.junit.jupiter.api.Test;

final class EmotionExpressionDetectorTest {
    private final EmotionExpressionDetector detector = new EmotionExpressionDetector();

    @Test
    void afraidKeywordIsDetected() {
        assertEquals("afraid", detector.detect("나 너무 무서워").orElseThrow());
    }

    @Test
    void noEmotionReturnsEmpty() {
        assertTrue(detector.detect("그냥 가자").isEmpty());
    }

    @Test
    void emphasisRaisesIntensity() {
        assertTrue(detector.getEmotionIntensity("너무 좋아!!") > 1.0D);
    }

    @Test
    void testToneDetection() {
        assertEquals(EmotionExpressionDetector.PlayerTone.URGENT, detector.detectTone("빨리 도와줘"));
    }

    @Test
    void testResponseAdaptation() {
        assertTrue(detector.shouldAdaptResponse(EmotionExpressionDetector.PlayerTone.NEGATIVE, EmotionState.SAD));
    }
}
