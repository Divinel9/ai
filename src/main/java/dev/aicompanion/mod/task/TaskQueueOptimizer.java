package dev.aicompanion.mod.task;

import dev.aicompanion.mod.ai.CompanionPerceptionSnapshot;
import java.util.List;

public final class TaskQueueOptimizer {
    private final TaskPriorityEngine priorityEngine = new TaskPriorityEngine();

    public List<CompanionTask> optimize(List<CompanionTask> tasks, CompanionPerceptionSnapshot perception) {
        return this.priorityEngine.rank(tasks, perception);
    }

    public String statusCode(List<CompanionTask> tasks, CompanionPerceptionSnapshot perception) {
        List<CompanionTask> ranked = optimize(tasks, perception);
        return "task:queue_optimizer:size=" + ranked.size() + ":head=" + (ranked.isEmpty() ? "none" : TaskSurfaceSupport.compactTaskLabel(ranked.get(0)));
    }
}
