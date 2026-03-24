package dev.aicompanion.mod.task.quality;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.task.CompanionTask;
import dev.aicompanion.mod.task.TaskResultSummary;
import org.junit.jupiter.api.Test;

final class PostExecutionVerifierTest {
    @Test
    void testMiningOutputVerified() {
        CompanionTask task = new CompanionTask("MINE", "iron", "test", new JsonObject(), 0L, "");
        TaskResultSummary.TaskResult result = new TaskResultSummary.TaskResult("1", "completed", 20, "iron_ore_collected");

        assertTrue(new PostExecutionVerifier().verifyAfterExecution(task, result).verified());
    }
}
