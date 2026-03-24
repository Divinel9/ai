package dev.aicompanion.mod.task.multitask;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.task.CompanionTask;
import dev.aicompanion.mod.task.TaskPriority;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

final class DynamicRebalancerTest {
    @Test
    void testCombatRebalance() {
        List<CompanionTask> tasks = new ArrayList<>();
        CompanionTask combat = new CompanionTask("COMBAT_ATTACK", "combat", "test", new JsonObject(), 0L, "");
        tasks.add(combat);

        new DynamicRebalancer().rebalance(tasks, null, null);

        assertEquals(TaskPriority.NORMAL, combat.priority());
    }
}
