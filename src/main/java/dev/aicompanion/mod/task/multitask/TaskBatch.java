package dev.aicompanion.mod.task.multitask;

import java.util.List;

public record TaskBatch(String actionId, List<String> taskIds, float similarityScore) {
    public TaskBatch {
        actionId = actionId == null ? "unknown" : actionId;
        taskIds = taskIds == null ? List.of() : List.copyOf(taskIds);
        similarityScore = Math.max(0.0f, Math.min(1.0f, similarityScore));
    }
}
