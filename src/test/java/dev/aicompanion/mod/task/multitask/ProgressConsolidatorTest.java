package dev.aicompanion.mod.task.multitask;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.task.CompanionTask;
import java.util.List;
import org.junit.jupiter.api.Test;

final class ProgressConsolidatorTest {
    @Test
    void testThreeTasksConsolidated() {
        ProgressConsolidator.ConsolidatedProgress progress = new ProgressConsolidator().consolidate(
            List.of(
                new CompanionTask("A", "a", "test", new JsonObject(), 0L, ""),
                new CompanionTask("B", "b", "test", new JsonObject(), 0L, ""),
                new CompanionTask("C", "c", "test", new JsonObject(), 0L, "")
            )
        );

        assertEquals(3, progress.taskCount());
    }
}
