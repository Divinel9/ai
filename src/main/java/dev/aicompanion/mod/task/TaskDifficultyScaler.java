package dev.aicompanion.mod.task;

import dev.aicompanion.mod.ai.CompanionPerceptionSnapshot;

public final class TaskDifficultyScaler {
    public int scale(CompanionTask task, CompanionPerceptionSnapshot perception) {
        int score = switch (TaskSurfaceSupport.domain(task)) {
            case "combat" -> 60;
            case "build" -> 45;
            case "gather", "farm" -> 40;
            case "explore" -> 50;
            default -> 35;
        };
        if (perception != null && perception.isDangerous()) {
            score += 25;
        }
        score += Math.max(0, TaskSurfaceSupport.requestedAmount(task) - 1) * 4;
        return TaskRound2Support.clampPercent(score);
    }

    public String statusCode(CompanionTask task, CompanionPerceptionSnapshot perception) {
        return "task:difficulty:task=" + TaskSurfaceSupport.compactTaskLabel(task) + ":score=" + scale(task, perception);
    }
}
