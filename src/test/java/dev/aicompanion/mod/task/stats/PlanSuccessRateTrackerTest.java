package dev.aicompanion.mod.task.stats;

import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.task.history.PlanHistoryLogger;
import org.junit.jupiter.api.Test;

final class PlanSuccessRateTrackerTest {
    @Test
    void testMiningPlanSuccessRate() {
        PlanSuccessRateTracker tracker = new PlanSuccessRateTracker();
        for (int i = 0; i < 5; i++) {
            tracker.record(new PlanHistoryLogger.PlanRecord("mine", 2, PlanHistoryLogger.PlanOutcome.SUCCESS));
        }
        assertTrue(tracker.getSuccessRate("mine") >= 1.0f);
    }
}
