package dev.aicompanion.mod.task.multitask;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.task.CompanionTask;
import dev.aicompanion.mod.task.TaskPriority;
import java.util.List;
import org.junit.jupiter.api.Test;

final class TaskAgingManagerTest {
    @Test
    void testOldTaskPriorityIncreased() {
        CompanionTask task = new CompanionTask("WAIT", "wait", "test", new JsonObject(), 0L, "");
        task.setPriority(TaskPriority.LOW);

        new TaskAgingManager().applyAging(List.of(task), 3000L);

        assertEquals(TaskPriority.CRITICAL, task.priority());
    }
}
