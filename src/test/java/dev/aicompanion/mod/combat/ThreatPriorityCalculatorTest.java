package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class ThreatPriorityCalculatorTest {
    @Test
    void creeperScoresAboveZombie() {
        int creeper = ThreatPriorityCalculator.computeScoreForTest("creeper", 5.0D, 1.0F);
        int zombie = ThreatPriorityCalculator.computeScoreForTest("zombie", 5.0D, 1.0F);

        assertTrue(creeper > zombie);
    }

    @Test
    void closerTargetScoresAboveFartherSameType() {
        int close = ThreatPriorityCalculator.computeScoreForTest("skeleton", 3.0D, 1.0F);
        int far = ThreatPriorityCalculator.computeScoreForTest("skeleton", 8.0D, 1.0F);

        assertTrue(close > far);
    }

    @Test
    void lowHealthTargetGetsAdditionalPriority() {
        int healthy = ThreatPriorityCalculator.computeScoreForTest("zombie", 5.0D, 1.0F);
        int weak = ThreatPriorityCalculator.computeScoreForTest("zombie", 5.0D, 0.25F);

        assertEquals(15, weak - healthy);
    }
}
