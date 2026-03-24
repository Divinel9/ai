package dev.aicompanion.mod.task.scheduler;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class DeadlineManager {
    public static final long DEADLINE_WARNING_TICKS = 600L;
    private static final double DEADLINE_WARNING_RATIO = 0.8D;
    private static final long OVERDUE_CANCEL_DELAY_TICKS = 200L;

    private final Map<String, Long> deadlines = new LinkedHashMap<>();
    private final Map<String, Long> created = new LinkedHashMap<>();

    public void setDeadline(String taskId, long deadlineTick) {
        if (taskId == null || taskId.isBlank()) {
            return;
        }
        this.deadlines.put(taskId, Math.max(0L, deadlineTick));
    }

    public void setDeadline(String taskId, long createdTick, long deadlineTick) {
        setDeadline(taskId, deadlineTick);
        this.created.put(taskId, Math.max(0L, createdTick));
    }

    public List<String> getOverdueTasks(long currentTick) {
        long safeCurrentTick = Math.max(0L, currentTick);
        return this.deadlines.entrySet().stream()
            .filter(entry -> entry.getValue() < safeCurrentTick)
            .map(Map.Entry::getKey)
            .toList();
    }

    public boolean isWarning(String taskId, long currentTick) {
        Long deadline = this.deadlines.get(taskId);
        Long createdTick = this.created.get(taskId);
        if (deadline == null || createdTick == null || deadline <= createdTick) {
            return false;
        }
        long elapsed = Math.max(0L, currentTick - createdTick);
        long total = deadline - createdTick;
        return elapsed >= Math.round(total * DEADLINE_WARNING_RATIO) && currentTick <= deadline;
    }

    public boolean shouldCancel(String taskId, long currentTick) {
        Long deadline = this.deadlines.get(taskId);
        return deadline != null && currentTick - deadline >= OVERDUE_CANCEL_DELAY_TICKS;
    }
}
