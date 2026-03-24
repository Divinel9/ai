package dev.aicompanion.mod.task.estimation;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.task.CompanionTask;
import org.junit.jupiter.api.Test;

final class TaskCostEstimatorV2Test {
    @Test
    void testMiningCostEstimate() {
        CompanionTask task = new CompanionTask("DIG_TERRAIN", "mine_iron", "test", new JsonObject(), 0L, "");
        TaskCostEstimatorV2.CostEstimate estimate = new TaskCostEstimatorV2().estimateCost(task, null);
        assertTrue(estimate.durabilityCost() >= 10);
    }
}
