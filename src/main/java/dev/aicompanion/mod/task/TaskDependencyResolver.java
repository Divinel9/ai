package dev.aicompanion.mod.task;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public final class TaskDependencyResolver {
    public DependencyStatus evaluate(CompanionTask task, Set<String> completedActions) {
        List<String> required = TaskSurfaceSupport.dependencies(task);
        Set<String> safeCompleted = completedActions == null ? Set.of() : Set.copyOf(completedActions);
        List<String> unresolved = required.stream().filter(dependency -> !safeCompleted.contains(dependency)).toList();
        return new DependencyStatus(required, unresolved);
    }

    public boolean canExecute(CompanionTask task, Set<String> completedActions) {
        return evaluate(task, completedActions).unresolved().isEmpty();
    }

    public Set<String> collectCompletedActions(List<CompanionTask> history) {
        Set<String> completed = new LinkedHashSet<>();
        for (CompanionTask task : TaskSurfaceSupport.safeTasks(history)) {
            if (task.status() == TaskStatus.COMPLETED) {
                completed.add(TaskSurfaceSupport.actionKey(task));
            }
        }
        return Set.copyOf(completed);
    }

    public record DependencyStatus(List<String> required, List<String> unresolved) {
        public DependencyStatus {
            required = required == null ? List.of() : List.copyOf(required);
            unresolved = unresolved == null ? List.of() : List.copyOf(unresolved);
        }

        public boolean ready() {
            return this.unresolved.isEmpty();
        }

        public String statusCode() {
            return "task:dependency:required=" + this.required.size() + ":unresolved=" + this.unresolved.size() + ":ready=" + ready();
        }

        public String summary() {
            return statusCode() + ":missing=" + (this.unresolved.isEmpty() ? "none" : String.join(",", this.unresolved));
        }
    }
}
