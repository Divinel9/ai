package dev.aicompanion.mod.task.multitask;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.task.CompanionTask;
import org.junit.jupiter.api.Test;

final class InterruptionRecoveryManagerTest {
    @Test
    void testRecoveryPlanCreated() {
        CompanionTask task = new CompanionTask("BUILD", "build", "test", new JsonObject(), 0L, "");

        InterruptionRecoveryManager.RecoveryPlan plan = new InterruptionRecoveryManager().planRecovery(task, "danger");

        assertEquals(task.id(), plan.taskId());
    }
}
