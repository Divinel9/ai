package dev.aicompanion.mod.ai.emotion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class EmotionDecayManagerTest {
    @Test
    void decaysEmotionIntensityTowardCalm() {
        EmotionDecayManager manager = new EmotionDecayManager();
        EmotionDecayManager.DecayResult result = manager.decay(EmotionState.ALERT, 0.3F, 2400L);
        assertEquals(EmotionState.CALM, result.nextEmotion());
        assertTrue(result.nextIntensity() < 0.3F);
    }
}
