package dev.aicompanion.mod.task.learning;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class ForgettingCurveSimulatorTest {
    @Test
    void testLongUnusedSkillDecays() {
        int updated = new ForgettingCurveSimulator().applyForgetting("mining", 80, 144000L);

        assertTrue(updated < 80);
    }
}
