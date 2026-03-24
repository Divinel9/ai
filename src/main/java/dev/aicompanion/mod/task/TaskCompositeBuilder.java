package dev.aicompanion.mod.task;

import java.util.List;

public final class TaskCompositeBuilder {
    public CompositePlan buildSequential(String objective, List<CompanionTask> tasks) {
        List<CompanionTask> safeTasks = TaskSurfaceSupport.safeTasks(tasks);
        return new CompositePlan(TaskRound2Support.normalize(objective), safeTasks, safeTasks.isEmpty() ? "empty" : "sequential");
    }

    public record CompositePlan(String objective, List<CompanionTask> tasks, String mode) {
        public CompositePlan {
            objective = objective == null || objective.isBlank() ? "general" : objective;
            tasks = tasks == null ? List.of() : List.copyOf(tasks);
            mode = mode == null || mode.isBlank() ? "sequential" : mode;
        }

        public String statusCode() {
            return "task:composite:objective=" + this.objective + ":count=" + this.tasks.size() + ":mode=" + this.mode;
        }
    }
}
