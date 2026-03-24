package dev.aicompanion.mod.task.multitask;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.task.CompanionTask;
import dev.aicompanion.mod.task.TaskPriority;
import java.util.List;
import org.junit.jupiter.api.Test;

final class CognitiveLoadSimulatorTest {
    @Test
    void testOverloadDetected() {
        CompanionTask a = new CompanionTask("A", "a", "test", new JsonObject(), 0L, "");
        CompanionTask b = new CompanionTask("B", "b", "test", new JsonObject(), 0L, "");
        CompanionTask c = new CompanionTask("C", "c", "test", new JsonObject(), 0L, "");
        a.setPriority(TaskPriority.CRITICAL);
        b.setPriority(TaskPriority.CRITICAL);
        c.setPriority(TaskPriority.HIGH);

        float load = new CognitiveLoadSimulator().simulateLoad(List.of(a, b, c));

        assertTrue(load >= CognitiveLoadSimulator.COGNITIVE_OVERLOAD_THRESHOLD);
    }
}
