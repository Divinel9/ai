package dev.aicompanion.mod.task;

import dev.aicompanion.mod.task.history.TaskHistory;

public final class TaskCompletionReward {
    public RewardPlan rewardFor(CompanionTask task, TaskHistory history) {
        if (task == null) {
            return new RewardPlan(0, 0, 0, "task:reward:none");
        }
        int trust = switch (TaskSurfaceSupport.domain(task)) {
            case "combat" -> 3;
            case "build", "farm" -> 2;
            default -> 1;
        };
        int memoryImportance = Math.max(1, task.priority() == TaskPriority.CRITICAL ? 4 : 2);
        int celebration = history != null && history.getSuccessRate() >= 0.8D ? 2 : 1;
        return new RewardPlan(trust, memoryImportance, celebration,
            "task:reward:domain=" + TaskSurfaceSupport.domain(task) + ":trust=" + trust + ":memory=" + memoryImportance + ":celebration=" + celebration);
    }

    public record RewardPlan(int trustDelta, int memoryImportance, int celebrationScore, String statusCode) {
        public RewardPlan {
            trustDelta = Math.max(0, trustDelta);
            memoryImportance = Math.max(0, memoryImportance);
            celebrationScore = Math.max(0, celebrationScore);
            statusCode = statusCode == null ? "" : statusCode;
        }
    }
}
