package dev.aicompanion.mod.task.estimation;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.task.CompanionTask;
import dev.aicompanion.mod.task.TaskCostEstimator;

public final class TaskCostEstimatorV2 {
    public static final float COST_OVERHEAD_FACTOR = 1.2f;

    private final TaskCostEstimator baseEstimator = new TaskCostEstimator();

    public CostEstimate estimateCost(CompanionTask task, CompanionEntity companion) {
        TaskCostEstimator.TaskCost base = this.baseEstimator.estimateCost(task);
        int overhead = Math.round(base.timeTicks() * (COST_OVERHEAD_FACTOR - 1.0f));
        int durabilityCost = estimateDurability(task);
        int resourceCost = base.resourceUnits() + (companion == null ? 0 : 1);
        return new CostEstimate(base.timeTicks() + overhead, durabilityCost, resourceCost);
    }

    private static int estimateDurability(CompanionTask task) {
        if (task == null) {
            return 0;
        }
        String actionId = task.actionId().toLowerCase();
        if (actionId.contains("dig") || actionId.contains("mine")) {
            return 12;
        }
        if (actionId.contains("build")) {
            return 4;
        }
        return 1;
    }

    public record CostEstimate(int timeTicks, int durabilityCost, int resourceCost) {
        public CostEstimate {
            timeTicks = Math.max(0, timeTicks);
            durabilityCost = Math.max(0, durabilityCost);
            resourceCost = Math.max(0, resourceCost);
        }
    }
}
