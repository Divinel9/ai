package dev.aicompanion.mod.task.multitask;

import dev.aicompanion.mod.task.CompanionTask;
import java.util.ArrayList;
import java.util.List;

public final class ProgressConsolidator {
    public static final int CONSOLIDATION_MAX_TASKS = 10;

    public ConsolidatedProgress consolidate(List<CompanionTask> tasks) {
        if (tasks == null || tasks.isEmpty()) {
            return new ConsolidatedProgress(0, 0, List.of(), "task:multitask:progress:tasks=0");
        }
        int limited = Math.min(CONSOLIDATION_MAX_TASKS, tasks.size());
        int activeCount = 0;
        List<String> ids = new ArrayList<>();
        for (int index = 0; index < limited; index++) {
            CompanionTask task = tasks.get(index);
            if (task == null) {
                continue;
            }
            ids.add(task.id());
            if (!task.isTerminal()) {
                activeCount++;
            }
        }
        return new ConsolidatedProgress(limited, activeCount, List.copyOf(ids), "task:multitask:progress:tasks=" + limited + ":active=" + activeCount);
    }

    public record ConsolidatedProgress(int taskCount, int activeCount, List<String> taskIds, String statusCode) {
        public ConsolidatedProgress {
            taskCount = Math.max(0, taskCount);
            activeCount = Math.max(0, activeCount);
            taskIds = taskIds == null ? List.of() : List.copyOf(taskIds);
            statusCode = statusCode == null ? "" : statusCode;
        }
    }
}
