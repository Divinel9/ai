package dev.aicompanion.mod.task;

import java.util.Set;

public final class TaskConditionChecker {
    public ConditionReport evaluate(CompanionTask task, Set<String> resolvedDependencies, long timeOfDay) {
        TaskDependencyResolver.DependencyReport dependencyReport = new TaskDependencyResolver().evaluate(task, resolvedDependencies);
        boolean executable = dependencyReport.ready() && (task == null || task.isExecutableAt(timeOfDay));
        return new ConditionReport(executable, dependencyReport.required(), dependencyReport.unresolved(), task == null ? "none" : task.timeCondition());
    }

    public record ConditionReport(boolean executable, int required, int unresolved, String timeCondition) {
        public String statusCode() {
            return "task:condition:executable=" + this.executable + ":required=" + this.required + ":unresolved=" + this.unresolved + ":time=" + this.timeCondition;
        }
    }
}
