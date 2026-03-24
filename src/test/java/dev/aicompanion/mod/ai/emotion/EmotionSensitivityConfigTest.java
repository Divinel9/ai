package dev.aicompanion.mod.ai.emotion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.ai.personality.PersonalityType;
import org.junit.jupiter.api.Test;

final class EmotionSensitivityConfigTest {
    @Test
    void testSensitivityRange() {
        EmotionSensitivityConfig config = new EmotionSensitivityConfig();
        config.setSensitivity(3.0D);
        assertEquals(2.0D, config.getSensitivity(), 1.0E-9D);
    }

    @Test
    void testPersonalitySensitivity() {
        EmotionSensitivityConfig config = new EmotionSensitivityConfig();
        assertTrue(config.adjustByPersonality(PersonalityType.CAUTIOUS) > 1.0D);
    }
}
