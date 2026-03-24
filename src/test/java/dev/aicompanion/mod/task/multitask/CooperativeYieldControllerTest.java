package dev.aicompanion.mod.task.multitask;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.task.CompanionTask;
import org.junit.jupiter.api.Test;

final class CooperativeYieldControllerTest {
    @Test
    void testYieldAfterQuantum() {
        CompanionTask current = new CompanionTask("BUILD", "build", "test", new JsonObject(), 0L, "");
        assertTrue(new CooperativeYieldController().shouldYield(current, CooperativeYieldController.YIELD_QUANTUM_TICKS, 0));
    }
}
