package dev.aicompanion.mod.task.sla;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class TaskSlaTrackerTest {
    private final TaskSlaTracker tracker = new TaskSlaTracker();

    @Test
    void beforeThresholdIsOk() {
        tracker.setSla("build", 1000L);
        assertTrue(tracker.checkSla("build", 500L, 0L).endsWith("status=ok"));
    }

    @Test
    void nearDeadlineWarns() {
        tracker.setSla("build", 1000L);
        assertTrue(tracker.checkSla("build", 850L, 0L).endsWith("status=warning"));
    }

    @Test
    void pastDeadlineBreaches() {
        tracker.setSla("build", 1000L);
        assertTrue(tracker.checkSla("build", 1001L, 0L).endsWith("status=breach"));
    }
}
