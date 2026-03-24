package dev.aicompanion.mod.task.evaluation;

import dev.aicompanion.mod.task.CompanionTask;
import dev.aicompanion.mod.task.TaskStatus;

public final class TaskResultEvaluator {
    public TaskScore evaluate(String taskId, long duration, boolean success, int resourcesUsed) {
        int quality = success ? 20 : 5;
        int score = TaskScore.calculate(success, duration, resourcesUsed, quality);
        return new TaskScore(taskId, score, getGrade(score), success);
    }

    public String getGrade(int score) {
        return TaskScore.getGrade(score);
    }

    public String toStatusCode(TaskScore score) {
        return "task:result:id=" + score.taskId() + ":score=" + score.score() + ":grade=" + score.grade();
    }

    public TaskScore evaluate(CompanionTask task) {
        if (task == null) {
            return new TaskScore("", 0, "F", false);
        }
        boolean success = task.status() == TaskStatus.COMPLETED;
        String summary = task.resultSummary() == null ? "" : task.resultSummary();
        int resourcesUsed = summary.contains("partial") ? 5 : 1;
        return evaluate(task.actionId(), task.executionTicks(), success, resourcesUsed);
    }
}
