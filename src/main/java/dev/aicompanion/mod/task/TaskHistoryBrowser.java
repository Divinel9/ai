package dev.aicompanion.mod.task;

import java.util.List;

public final class TaskHistoryBrowser {
    public HistoryView browse(List<CompanionTask> history) {
        List<CompanionTask> safe = TaskSurfaceSupport.safeTasks(history);
        CompanionTask latest = safe.isEmpty() ? null : safe.get(safe.size() - 1);
        return new HistoryView(safe.size(), latest == null ? "none" : TaskSurfaceSupport.compactTaskLabel(latest), latest == null ? "none" : latest.status().name().toLowerCase(java.util.Locale.ROOT));
    }

    public record HistoryView(int entries, String latestTask, String latestStatus) {
        public String statusCode() {
            return "task:history_browser:entries=" + this.entries + ":latest=" + this.latestTask + ":status=" + this.latestStatus;
        }
    }
}
