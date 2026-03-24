package dev.aicompanion.mod.task;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class TaskControllerTest {
    @Test
    void resumesOnlyAfterSuccessfulCommandWhenQueueIsEmpty() {
        assertTrue(TaskController.shouldResumePausedTaskForTest(true, true, true));
        assertFalse(TaskController.shouldResumePausedTaskForTest(false, true, true));
        assertFalse(TaskController.shouldResumePausedTaskForTest(true, false, true));
        assertFalse(TaskController.shouldResumePausedTaskForTest(true, true, false));
    }

    @Test
    void formatsCommandStatsWithAverageLatency() {
        assertEquals(
            "player_command:stats:interrupts=2:completed=3:failed=1:avg_response=10",
            TaskController.statsCodeForTest(2, 3, 1, 40L)
        );
    }
}
