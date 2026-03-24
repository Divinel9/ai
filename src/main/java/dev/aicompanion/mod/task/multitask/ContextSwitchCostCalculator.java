package dev.aicompanion.mod.task.multitask;

import dev.aicompanion.mod.task.CompanionTask;

public final class ContextSwitchCostCalculator {
    public static final int SWITCH_BASE_COST_TICKS = 20;

    public int calculateSwitchCost(CompanionTask from, CompanionTask to) {
        if (from == null || to == null) {
            return SWITCH_BASE_COST_TICKS;
        }
        int cost = SWITCH_BASE_COST_TICKS;
        if (!from.actionId().equalsIgnoreCase(to.actionId())) {
            cost += 20;
        }
        if (!from.goal().equalsIgnoreCase(to.goal())) {
            cost += 10;
        }
        if (from.priority() != to.priority()) {
            cost += 5;
        }
        return cost;
    }
}
