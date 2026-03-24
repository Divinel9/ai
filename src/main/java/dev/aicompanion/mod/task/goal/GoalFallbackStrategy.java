package dev.aicompanion.mod.task.goal;

import java.util.Optional;

public final class GoalFallbackStrategy {
    public Optional<LongTermGoal> suggestAlternative(LongTermGoal failedGoal) {
        if (failedGoal == null) {
            return Optional.empty();
        }
        int nextTarget = Math.max(1, Math.max(failedGoal.currentValue(), failedGoal.targetValue() / 2));
        return Optional.of(new LongTermGoal(
            failedGoal.goalId() + "_alt",
            failedGoal.description(),
            failedGoal.targetMetric(),
            nextTarget,
            Math.min(failedGoal.currentValue(), nextTarget),
            failedGoal.createdTick(),
            failedGoal.priority()
        ));
    }
}
