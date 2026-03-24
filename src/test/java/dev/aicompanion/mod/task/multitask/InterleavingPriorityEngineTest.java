package dev.aicompanion.mod.task.multitask;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.task.CompanionTask;
import dev.aicompanion.mod.task.TaskPriority;
import java.util.List;
import org.junit.jupiter.api.Test;

final class InterleavingPriorityEngineTest {
    @Test
    void testHighPrioritySelected() {
        CompanionTask low = new CompanionTask("WAIT", "wait", "test", new JsonObject(), 0L, "");
        CompanionTask high = new CompanionTask("COMBAT", "combat", "test", new JsonObject(), 0L, "");
        low.setPriority(TaskPriority.LOW);
        high.setPriority(TaskPriority.HIGH);

        CompanionTask selected = new InterleavingPriorityEngine().selectNext(List.of(low, high), 100L);

        assertEquals(high.id(), selected.id());
    }
}
