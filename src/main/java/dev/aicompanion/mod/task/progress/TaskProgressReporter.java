package dev.aicompanion.mod.task.progress;

public final class TaskProgressReporter {
    public static final long REPORT_INTERVAL = 600L;
    public static final int PROGRESS_REPORT_INTERVAL = 100;
    public static final float PROGRESS_CHANGE_MIN = 0.05f;

    public String emitProgress(String taskId, int current, int total) {
        int safeTotal = Math.max(1, total);
        int pct = (int) Math.round((Math.max(0, current) * 100.0D) / safeTotal);
        return "task:progress:" + (taskId == null || taskId.isBlank() ? "task" : taskId) + ":" + Math.max(0, current) + "/" + safeTotal + "=" + pct + "%";
    }

    public String emitProgress(String taskId, int current, int total, long etaTicks) {
        int safeTotal = Math.max(1, total);
        int pct = (int) Math.round((Math.max(0, current) * 100.0D) / safeTotal);
        String safeTaskId = taskId == null || taskId.isBlank() ? "task" : taskId;
        return "task:progress:name=" + safeTaskId + ":pct=" + pct + ":eta=" + Math.max(0L, etaTicks);
    }

    public boolean shouldReport(long lastReportTick, long currentTick) {
        return currentTick - lastReportTick >= REPORT_INTERVAL;
    }
}
