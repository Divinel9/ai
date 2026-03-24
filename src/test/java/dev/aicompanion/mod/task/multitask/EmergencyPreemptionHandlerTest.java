package dev.aicompanion.mod.task.multitask;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.task.CompanionTask;
import dev.aicompanion.mod.task.TaskStatus;
import java.util.List;
import org.junit.jupiter.api.Test;

final class EmergencyPreemptionHandlerTest {
    @Test
    void testAllTasksSuspended() {
        CompanionTask a = new CompanionTask("A", "a", "test", new JsonObject(), 0L, "");
        CompanionTask b = new CompanionTask("B", "b", "test", new JsonObject(), 0L, "");
        CompanionTask emergency = new CompanionTask("EMERGENCY", "emergency", "test", new JsonObject(), 10L, "");
        a.markActive(1L);
        b.markActive(1L);

        new EmergencyPreemptionHandler().preemptAll(List.of(a, b), emergency);

        assertEquals(TaskStatus.BLOCKED, a.status());
        assertEquals(TaskStatus.BLOCKED, b.status());
    }
}
