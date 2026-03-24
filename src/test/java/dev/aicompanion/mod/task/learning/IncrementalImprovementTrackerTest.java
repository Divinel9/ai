package dev.aicompanion.mod.task.learning;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class IncrementalImprovementTrackerTest {
    @Test
    void testSmallGainTracked() {
        IncrementalImprovementTracker tracker = new IncrementalImprovementTracker();
        tracker.recordImprovement("mining", 0.2f, 100L);
        tracker.recordImprovement("mining", 0.1f, 200L);

        assertEquals(2, tracker.getRecentImprovements(150).size());
    }
}
