package dev.aicompanion.mod.task.sla;

import java.util.HashMap;
import java.util.Map;

public final class TaskSlaTracker {
    public static final double WARNING_THRESHOLD = 0.8D;
    private final Map<String, Long> deadlines = new HashMap<>();

    public void setSla(String taskId, long deadlineTick) {
        if (taskId == null || taskId.isBlank()) {
            return;
        }
        this.deadlines.put(taskId, Math.max(0L, deadlineTick));
    }

    public String checkSla(String taskId, long currentTick, long startTick) {
        Long deadline = this.deadlines.get(taskId);
        if (deadline == null) {
            return "task:sla:id=" + taskId + ":status=ok";
        }
        String status = "ok";
        if (currentTick > deadline) {
            status = "breach";
        } else if (deadline > startTick) {
            double progress = (double) Math.max(0L, currentTick - startTick) / (double) (deadline - startTick);
            if (progress >= WARNING_THRESHOLD) {
                status = "warning";
            }
        }
        return "task:sla:id=" + taskId + ":status=" + status;
    }

    public String emitViolation(String taskId, long expectedTick, long actualTick) {
        String safeTaskId = taskId == null || taskId.isBlank() ? "task" : taskId;
        return "task:sla_violation:name=" + safeTaskId
            + ":expected=" + Math.max(0L, expectedTick)
            + ":actual=" + Math.max(0L, actualTick);
    }
}
