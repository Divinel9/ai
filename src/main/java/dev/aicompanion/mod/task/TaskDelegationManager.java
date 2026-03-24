package dev.aicompanion.mod.task;

import java.util.List;

public final class TaskDelegationManager {
    public DelegationPlan plan(List<CompanionTask> tasks, int helpers) {
        List<CompanionTask> safe = TaskSurfaceSupport.safeTasks(tasks);
        String mode = helpers > 1 && safe.size() > 1 ? "split" : "solo";
        return new DelegationPlan(Math.max(0, helpers), safe.size(), mode);
    }

    public record DelegationPlan(int helpers, int tasks, String mode) {
        public String statusCode() {
            return "task:delegation:helpers=" + this.helpers + ":tasks=" + this.tasks + ":mode=" + this.mode;
        }
    }
}
