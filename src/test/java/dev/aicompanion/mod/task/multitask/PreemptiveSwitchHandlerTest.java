package dev.aicompanion.mod.task.multitask;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.task.CompanionTask;
import dev.aicompanion.mod.task.TaskPriority;
import org.junit.jupiter.api.Test;

final class PreemptiveSwitchHandlerTest {
    @Test
    void testCriticalPreempts() {
        CompanionTask current = new CompanionTask("BUILD", "build", "test", new JsonObject(), 0L, "");
        CompanionTask incoming = new CompanionTask("COMBAT", "combat", "test", new JsonObject(), 0L, "");
        current.setPriority(TaskPriority.LOW);
        incoming.setPriority(TaskPriority.CRITICAL);

        assertTrue(new PreemptiveSwitchHandler().shouldPreempt(current, incoming));
    }
}
