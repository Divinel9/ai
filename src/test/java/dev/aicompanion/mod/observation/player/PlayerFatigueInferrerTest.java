package dev.aicompanion.mod.observation.player;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class PlayerFatigueInferrerTest {
    @Test
    void testLongSessionHighFatigue() {
        float fatigue = PlayerFatigueInferrer.inferFatigue(90000L, 18, 0);
        assertTrue(fatigue >= PlayerFatigueInferrer.FATIGUE_HIGH_THRESHOLD);
    }
}
