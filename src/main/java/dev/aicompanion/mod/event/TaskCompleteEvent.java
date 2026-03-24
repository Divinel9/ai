package dev.aicompanion.mod.event;

import java.util.Collections;
import java.util.List;

/**
 * Fired when a companion task completes.
 * Contains success/failure flag, items gained, and experience earned.
 */
public final class TaskCompleteEvent extends CompanionEvent {
    private final String taskType;
    private final boolean success;
    private final List<String> itemsGained;
    private final int xpEarned;
    private final String resultSummary;

    public TaskCompleteEvent(String source, String taskType, boolean success,
                             List<String> itemsGained, int xpEarned, String resultSummary) {
        super(source, "task_complete", false);
        this.taskType = taskType;
        this.success = success;
        this.itemsGained = itemsGained != null
                ? Collections.unmodifiableList(itemsGained) : Collections.emptyList();
        this.xpEarned = xpEarned;
        this.resultSummary = resultSummary;
    }

    public String getTaskType() {
        return this.taskType;
    }

    public boolean isSuccess() {
        return this.success;
    }

    public List<String> getItemsGained() {
        return this.itemsGained;
    }

    public int getXpEarned() {
        return this.xpEarned;
    }

    public String getResultSummary() {
        return this.resultSummary;
    }

    @Override
    public String toString() {
        return "TaskCompleteEvent[type=" + this.taskType + ", success=" + this.success
                + ", items=" + this.itemsGained.size() + ", xp=" + this.xpEarned + "]";
    }
}
