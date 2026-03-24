package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class CraftingTaskControllerTest {

    @Test
    void testSmeltingPlan() {
        CraftingTaskController.SmeltingPlan plan = CraftingTaskController.planSmelting("iron_ore", 16);

        assertEquals("iron_ingot", plan.outputId());
        assertEquals(3200L, plan.estimatedTicks());
        assertTrue(plan.statusCode().contains("smelt:plan:item=iron_ingot:count=16:ticks=3200"));
    }

    @Test
    void testSmeltingDone() {
        assertEquals("smelt:done:iron_ingot:16", CraftingTaskController.checkSmeltingDone("iron_ingot", 3200L, 16));
        assertEquals("", CraftingTaskController.checkSmeltingDone("iron_ingot", 3000L, 16));
    }

    @Test
    void queuedFurnaceVerificationRequiresFuelWhenNeeded() {
        assertTrue(CraftingTaskController.verifyFurnaceQueuedState(true, 1, true, true));
        assertEquals(false, CraftingTaskController.verifyFurnaceQueuedState(true, 1, false, true));
    }
}
