package dev.aicompanion.mod.event;

import java.util.Collections;
import java.util.List;

/**
 * Fired when a companion task begins execution.
 * Contains task type, estimated duration, and list of resources needed.
 */
public final class TaskStartEvent extends CompanionEvent {
    private final String taskType;
    private final String taskGoal;
    private final long estimatedDurationTicks;
    private final List<String> resourcesNeeded;

    public TaskStartEvent(String source, String taskType, String taskGoal,
                          long estimatedDurationTicks, List<String> resourcesNeeded) {
        super(source, "task_start", true);
        this.taskType = taskType;
        this.taskGoal = taskGoal;
        this.estimatedDurationTicks = estimatedDurationTicks;
        this.resourcesNeeded = resourcesNeeded != null
                ? Collections.unmodifiableList(resourcesNeeded) : Collections.emptyList();
    }

    public String getTaskType() {
        return this.taskType;
    }

    public String getTaskGoal() {
        return this.taskGoal;
    }

    public long getEstimatedDurationTicks() {
        return this.estimatedDurationTicks;
    }

    public List<String> getResourcesNeeded() {
        return this.resourcesNeeded;
    }

    @Override
    public String toString() {
        return "TaskStartEvent[type=" + this.taskType + ", goal=" + this.taskGoal
                + ", est=" + this.estimatedDurationTicks + "t]";
    }
}
