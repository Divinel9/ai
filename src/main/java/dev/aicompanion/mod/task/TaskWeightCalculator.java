package dev.aicompanion.mod.task;

import dev.aicompanion.mod.ai.CompanionPerceptionSnapshot;

public final class TaskWeightCalculator {
    public int calculate(CompanionTask task, CompanionPerceptionSnapshot perception) {
        if (task == null) {
            return 0;
        }
        int weight = TaskSurfaceSupport.priorityWeight(task.priority());
        weight += switch (TaskSurfaceSupport.domain(task)) {
            case "combat" -> 20;
            case "build", "farm" -> 12;
            case "gather", "explore" -> 10;
            default -> 6;
        };
        if (perception != null && perception.isDangerous() && "combat".equals(TaskSurfaceSupport.domain(task))) {
            weight += 15;
        }
        return Math.max(0, Math.min(140, weight));
    }

    public String statusCode(CompanionTask task, CompanionPerceptionSnapshot perception) {
        return "task:weight:task=" + TaskSurfaceSupport.compactTaskLabel(task) + ":value=" + calculate(task, perception);
    }
}
