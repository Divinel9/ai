package dev.aicompanion.mod.task.goal;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class MilestoneTrackerTest {
    @Test
    void testMilestoneRecorded() {
        MilestoneTracker tracker = new MilestoneTracker();
        tracker.recordMilestone("goal-1", "start", 120L);
        assertEquals(1, tracker.getMilestones("goal-1").size());
    }
}
