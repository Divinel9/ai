package dev.aicompanion.mod.task;

import java.util.ArrayList;
import java.util.List;

public final class TaskParallelExecutor {
    private final TaskConflictDetector conflictDetector = new TaskConflictDetector();

    public ParallelPlan plan(List<CompanionTask> candidates) {
        List<CompanionTask> safeTasks = TaskSurfaceSupport.safeTasks(candidates);
        List<TaskConflictDetector.TaskConflict> conflicts = this.conflictDetector.detect(safeTasks);
        List<CompanionTask> runnable = new ArrayList<>();
        for (CompanionTask task : safeTasks) {
            boolean blocked = conflicts.stream()
                .anyMatch(conflict -> conflict.leftTaskId().equals(task.id()) || conflict.rightTaskId().equals(task.id()));
            if (!blocked) {
                runnable.add(task);
            }
        }
        return new ParallelPlan(List.copyOf(runnable), conflicts);
    }

    public record ParallelPlan(List<CompanionTask> runnable, List<TaskConflictDetector.TaskConflict> conflicts) {
        public ParallelPlan {
            runnable = runnable == null ? List.of() : List.copyOf(runnable);
            conflicts = conflicts == null ? List.of() : List.copyOf(conflicts);
        }

        public String statusCode() {
            return "task:parallel:runnable=" + this.runnable.size() + ":conflicts=" + this.conflicts.size();
        }
    }
}
