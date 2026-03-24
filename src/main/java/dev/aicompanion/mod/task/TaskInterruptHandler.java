package dev.aicompanion.mod.task;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Optional;

public final class TaskInterruptHandler {
    static final int MAX_INTERRUPT_DEPTH = 3;
    private final Deque<String> taskStack = new ArrayDeque<>();

    public String interrupt(String currentTask, String reason) {
        if (currentTask == null || currentTask.isBlank() || this.taskStack.size() >= MAX_INTERRUPT_DEPTH) {
            return null;
        }
        this.taskStack.push(currentTask);
        return "task:interrupt:" + currentTask + ":" + (reason == null ? "" : reason);
    }

    public Optional<String> resume() {
        return this.taskStack.isEmpty() ? Optional.empty() : Optional.ofNullable(this.taskStack.pop());
    }

    public int getInterruptDepth() {
        return this.taskStack.size();
    }
}
