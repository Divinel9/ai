package dev.aicompanion.mod.task;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.task.history.TaskHistory;
import java.util.List;
import java.util.Locale;

public final class TaskRound2Support {
    private TaskRound2Support() {
    }

    public static String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT).replace(' ', '_');
    }

    public static CompanionTask autoTask(String actionId, String goal, String targetKey, String targetValue, long currentTick, TaskPriority priority) {
        JsonObject params = new JsonObject();
        if (targetKey != null && !targetKey.isBlank() && targetValue != null && !targetValue.isBlank()) {
            params.addProperty(targetKey, normalize(targetValue));
        }
        return TaskSurfaceSupport.createAutoTask(actionId, goal, "auto_round2", params, currentTick, priority);
    }

    public static int clampPercent(int value) {
        return Math.max(0, Math.min(100, value));
    }

    public static long averageDuration(List<TaskHistory.TaskRecord> history, String taskKey) {
        if (history == null || history.isEmpty()) {
            return 0L;
        }
        return Math.round(history.stream()
            .filter(record -> normalize(record.taskId()).contains(normalize(taskKey)))
            .mapToLong(TaskHistory.TaskRecord::durationTicks)
            .average()
            .orElse(0.0D));
    }

    public static double successRate(List<TaskHistory.TaskRecord> history, String taskKey) {
        if (history == null || history.isEmpty()) {
            return 0.0D;
        }
        List<TaskHistory.TaskRecord> filtered = history.stream()
            .filter(record -> normalize(record.taskId()).contains(normalize(taskKey)))
            .toList();
        if (filtered.isEmpty()) {
            return 0.0D;
        }
        long success = filtered.stream().filter(TaskHistory.TaskRecord::success).count();
        return success / (double) filtered.size();
    }

    public static String percentBar(int percent) {
        int safe = clampPercent(percent);
        int filled = Math.max(0, Math.min(10, (int) Math.round(safe / 10.0D)));
        return "[" + "#".repeat(filled) + "-".repeat(10 - filled) + "]";
    }
}
