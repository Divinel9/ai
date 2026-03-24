package dev.aicompanion.mod.task.quality;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.task.CompanionTask;
import dev.aicompanion.mod.task.TaskStatus;
import java.util.ArrayList;
import java.util.List;

public final class StateConsistencyValidator {
    public static final int CONSISTENCY_CHECK_FIELDS = 8;

    public List<String> validateConsistency(CompanionEntity companion) {
        List<String> issues = new ArrayList<>();
        if (companion == null) {
            issues.add("missing_companion");
            return issues;
        }
        companion.getTaskQueue().peek().ifPresent(task -> validateHeadTask(task, companion, issues));
        if (companion.getTaskQueue().isPaused() && companion.getTaskQueue().hasRunnableTask()) {
            issues.add("paused_queue_has_runnable_task");
        }
        if (companion.getBehaviorSettings().getLastWorkCycleSummary().isBlank() && companion.getTaskQueue().lastTerminalTask().isPresent()) {
            issues.add("missing_terminal_summary");
        }
        if (companion.getMemorySystem().snapshot().isEmpty() && companion.getMemorySystem().snapshotPointsOfInterest().isEmpty()) {
            issues.add("memory_surface_empty");
        }
        return List.copyOf(issues);
    }

    private static void validateHeadTask(CompanionTask task, CompanionEntity companion, List<String> issues) {
        if (task.status() == TaskStatus.ACTIVE && companion.getBehaviorSettings().getLastWorkCycleSummary().isBlank()) {
            issues.add("active_task_missing_work_summary");
        }
        if (task.status() == TaskStatus.BLOCKED && task.reason().isBlank()) {
            issues.add("blocked_task_missing_reason");
        }
        if (task.isTerminal() && task.resultSummary().isBlank()) {
            issues.add("terminal_task_missing_result_summary");
        }
    }
}
