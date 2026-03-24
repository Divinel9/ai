package dev.aicompanion.mod.task.priority;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.task.CompanionTask;
import org.junit.jupiter.api.Test;

final class PriorityRebalancerTest {
    @Test
    void testCombatPriorityRaise() {
        CompanionTask task = new CompanionTask("COMBAT_ATTACK", "combat_zombie", "test", new JsonObject(), 0L, "");
        assertTrue(PriorityRebalancer.shouldRaisePriority(task));
    }
}
