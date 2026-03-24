package dev.aicompanion.mod.ai.emotion;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class EmotionSocialInfluenceTest {
    @Test
    void favorsAlertUnderHostilePressure() {
        EmotionSocialInfluence influence = new EmotionSocialInfluence();
        EmotionSocialInfluence.SocialEffect effect = influence.evaluate(false, 0, 0, 1, 3);
        assertEquals(EmotionState.ALERT, effect.emotion());
    }
}
