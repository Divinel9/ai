package dev.aicompanion.mod.ai.emotion;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class EmotionContagionSystemTest {
    @Test
    void testCombatContagion() {
        EmotionContagionSystem system = new EmotionContagionSystem();
        assertEquals(EmotionState.EXCITED, system.onPlayerCombatActivity(true, 3));
    }

    @Test
    void testMiningContagion() {
        EmotionContagionSystem system = new EmotionContagionSystem();
        assertEquals(EmotionState.EXCITED, system.onPlayerMiningActivity(10));
    }
}
