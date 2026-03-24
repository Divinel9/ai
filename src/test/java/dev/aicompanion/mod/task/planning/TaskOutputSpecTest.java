package dev.aicompanion.mod.task.planning;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.task.CompanionTask;
import org.junit.jupiter.api.Test;

final class TaskOutputSpecTest {
    @Test
    void testMiningOutputValidated() {
        JsonObject params = new JsonObject();
        params.addProperty("expected_status_prefix", "mine:");
        CompanionTask task = new CompanionTask("MINE_ORE", "mine", "test", params, 0L, "");

        assertTrue(new TaskOutputSpec().validateOutput(task, new TaskOutputSpec.TaskResult("mine:complete", "ore", 2)));
    }
}
