package dev.aicompanion.mod.task.goal;

import java.util.Locale;
import java.util.Optional;

public final class PlayerGoalCommand {
    public Optional<LongTermGoal> parse(String metric, int target, long createdTick) {
        if (metric == null || metric.isBlank() || target <= 0) {
            return Optional.empty();
        }
        String normalized = metric.trim().toLowerCase(Locale.ROOT);
        return Optional.of(new LongTermGoal(
            normalized + "_" + target,
            "goal:" + normalized,
            normalized,
            target,
            0,
            Math.max(0L, createdTick),
            GoalPriority.RESOURCE
        ));
    }

    public String emitCode(LongTermGoal goal) {
        if (goal == null) {
            return "task:goal_set:name=unknown:target=0";
        }
        return "task:goal_set:name=" + goal.goalId() + ":target=" + goal.targetValue();
    }
}
