package dev.aicompanion.mod.task.learning;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class MasteryThresholdManagerTest {
    @Test
    void testMasteryAchieved() {
        boolean mastered = new MasteryThresholdManager().isMastered("building", 95, 0.9f);

        assertTrue(mastered);
    }
}
