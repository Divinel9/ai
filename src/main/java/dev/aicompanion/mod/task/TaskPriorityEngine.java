package dev.aicompanion.mod.task;

import dev.aicompanion.mod.ai.CompanionPerceptionSnapshot;
import java.util.Comparator;
import java.util.List;

public final class TaskPriorityEngine {
    public TaskPriority evaluate(CompanionTask task, CompanionPerceptionSnapshot perception, boolean playerRequested, boolean deadlineSoon) {
        double score = score(task, perception, playerRequested, deadlineSoon);
        if (score >= 95.0D) {
            return TaskPriority.CRITICAL;
        }
        if (score >= 75.0D) {
            return TaskPriority.HIGH;
        }
        if (score >= 45.0D) {
            return TaskPriority.NORMAL;
        }
        return TaskPriority.LOW;
    }

    public double score(CompanionTask task, CompanionPerceptionSnapshot perception, boolean playerRequested, boolean deadlineSoon) {
        double total = TaskSurfaceSupport.priorityWeight(task == null ? TaskPriority.NORMAL : task.priority());
        if (playerRequested) {
            total += 18.0D;
        }
        if (deadlineSoon) {
            total += 10.0D;
        }
        if (perception != null && perception.isDangerous() && "combat".equals(TaskSurfaceSupport.domain(task))) {
            total += 24.0D;
        }
        if (perception != null && perception.hasNearbyResources() && "gather".equals(TaskSurfaceSupport.domain(task))) {
            total += 12.0D;
        }
        if ("any".equals(task == null ? "any" : task.timeCondition())) {
            total += 4.0D;
        }
        return Math.max(0.0D, Math.min(120.0D, total));
    }

    public List<CompanionTask> rank(List<CompanionTask> tasks, CompanionPerceptionSnapshot perception) {
        return TaskSurfaceSupport.safeTasks(tasks).stream()
            .sorted(Comparator
                .comparingDouble((CompanionTask task) -> score(task, perception, false, false)).reversed()
                .thenComparingLong(CompanionTask::createdAt))
            .toList();
    }

    public String statusCode(CompanionTask task, CompanionPerceptionSnapshot perception) {
        TaskPriority resolved = evaluate(task, perception, false, false);
        return "task:priority_engine:task=" + TaskSurfaceSupport.compactTaskLabel(task) + ":priority=" + resolved.name().toLowerCase(java.util.Locale.ROOT);
    }
}
