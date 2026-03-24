package dev.aicompanion.mod.task.multitask;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.task.CompanionTask;
import org.junit.jupiter.api.Test;

final class TaskMigrationHandlerTest {
    @Test
    void testTaskMigrated() {
        TaskMigrationHandler.MigrationResult result = new TaskMigrationHandler().migrate(
            new CompanionTask("BUILD", "build", "test", new JsonObject(), 0L, ""),
            "build",
            "utility"
        );
        assertEquals("build", result.fromDomain());
    }
}
