package dev.aicompanion.mod.task.learning;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class SkillLevelTrackerTest {
    @Test
    void testMiningSkillIncrease() {
        SkillLevelTracker tracker = new SkillLevelTracker();
        tracker.recordOutcome("mining", true);

        assertTrue(tracker.getSkillLevel("mining") > 0);
    }
}
