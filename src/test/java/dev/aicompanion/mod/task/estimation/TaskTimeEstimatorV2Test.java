package dev.aicompanion.mod.task.estimation;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.task.CompanionTask;
import dev.aicompanion.mod.task.CompanionTaskQueue;
import org.junit.jupiter.api.Test;

final class TaskTimeEstimatorV2Test {
    @Test
    void testMiningTimeEstimate() {
        CompanionTaskQueue queue = new CompanionTaskQueue();
        CompanionTask first = new CompanionTask("DIG_TERRAIN", "mine", "test", new JsonObject(), 0L, "");
        first.markCompleted(120L, "");
        queue.replaceWith(java.util.List.of(first), 120L, "");
        CompanionTask task = new CompanionTask("DIG_TERRAIN", "mine", "test", new JsonObject(), 0L, "");
        assertTrue(TaskTimeEstimatorV2.estimateTicks(task, queue) >= 0);
    }
}
