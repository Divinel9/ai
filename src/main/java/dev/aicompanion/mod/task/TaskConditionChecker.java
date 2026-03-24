package dev.aicompanion.mod.task;

import java.util.Set;

public final class TaskConditionChecker {
    public ConditionReport evaluate(CompanionTask task, Set<String> resolvedDependencies, long timeOfDay) {
        TaskDependencyResolver.DependencyStatus dependencyReport = new TaskDependencyResolver().evaluate(task, resolvedDependencies);
        boolean allResolved = dependencyReport.unresolved().isEmpty();
        boolean executable = allResolved && task != null;
        return new ConditionReport(executable, dependencyReport.required().size(), dependencyReport.unresolved().size(), "none");
    }

    public record ConditionReport(boolean executable, int required, int unresolved, String timeCondition) {
        public String statusCode() {
            return "task:condition:executable=" + this.executable + ":required=" + this.required + ":unresolved=" + this.unresolved + ":time=" + this.timeCondition;
        }
    }
}
