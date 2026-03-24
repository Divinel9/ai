package dev.aicompanion.mod.task.multitask;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.task.CompanionTask;
import org.junit.jupiter.api.Test;

final class ContextSwitchCostCalculatorTest {
    @Test
    void testDifferentTypesHighCost() {
        CompanionTask mine = new CompanionTask("MINE", "mine", "test", new JsonObject(), 0L, "");
        CompanionTask build = new CompanionTask("BUILD", "build", "test", new JsonObject(), 0L, "");

        int cost = new ContextSwitchCostCalculator().calculateSwitchCost(mine, build);

        assertTrue(cost > ContextSwitchCostCalculator.SWITCH_BASE_COST_TICKS);
    }
}
