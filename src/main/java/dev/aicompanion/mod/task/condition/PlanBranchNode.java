package dev.aicompanion.mod.task.condition;

import dev.aicompanion.mod.task.CompanionTask;

public final class PlanBranchNode {
    public static final int MAX_BRANCH_DEPTH = 5;

    public CompanionTask evaluate(PlanCondition condition, CompanionTask thenTask, CompanionTask elseTask) {
        if (condition == null) {
            return elseTask;
        }
        return condition.truthy() ? thenTask : elseTask;
    }

    public record PlanCondition(boolean truthy) {}
}
