package dev.aicompanion.mod.task;

import java.util.List;

public final class TaskCollaborationPlanner {
    public CollaborationPlan plan(List<CompanionTask> tasks, int collaborators) {
        List<CompanionTask> safe = TaskSurfaceSupport.safeTasks(tasks);
        String allocation = safe.isEmpty() ? "idle" : TaskSurfaceSupport.domain(safe.get(0));
        String mode = collaborators > 1 ? "shared" : "solo";
        return new CollaborationPlan(Math.max(0, collaborators), allocation, mode);
    }

    public record CollaborationPlan(int collaborators, String allocation, String mode) {
        public String statusCode() {
            return "task:collaboration:collaborators=" + this.collaborators + ":allocation=" + this.allocation + ":mode=" + this.mode;
        }
    }
}
