package dev.aicompanion.mod.ai.emotion;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class EmotionSpeedModifierTest {
    @Test void testAfraidSpeed() {
        assertEquals(1.3D, new EmotionSpeedModifier().getSpeedMultiplier(EmotionState.AFRAID));
    }

    @Test void testTiredSpeed() {
        assertEquals(0.8D, new EmotionSpeedModifier().getSpeedMultiplier(EmotionState.TIRED));
    }

    @Test void testExcitedSpeed() {
        assertEquals(1.1D, new EmotionSpeedModifier().getSpeedMultiplier(EmotionState.EXCITED));
    }

    @Test void testIntensityAdjustedSpeed() {
        assertEquals(1.15D, new EmotionSpeedModifier().getAdjustedMultiplier(EmotionState.AFRAID, 0.5F), 1.0E-6D);
    }
}
