package dev.aicompanion.mod.task.group;

import java.util.ArrayList;
import java.util.List;

public final class TaskGroup {
    private final String name;
    private final List<String> tasks = new ArrayList<>();
    private int completed;

    public TaskGroup(String name) {
        this.name = name == null || name.isBlank() ? "group" : name;
    }

    public void addTask(String taskId) {
        if (taskId == null || taskId.isBlank()) {
            return;
        }
        this.tasks.add(taskId);
    }

    public void markCompleted(String taskId) {
        if (taskId == null || taskId.isBlank() || !this.tasks.contains(taskId)) {
            return;
        }
        this.completed = Math.min(this.tasks.size(), this.completed + 1);
    }

    public boolean isComplete() {
        return !this.tasks.isEmpty() && this.completed >= this.tasks.size();
    }

    public String emitCompleteCode() {
        return "task:group_complete:name=" + this.name + ":tasks=" + this.tasks.size();
    }
}
