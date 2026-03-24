package dev.aicompanion.mod.task.command;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

public final class CommandHistory {
    private static final int MAX_HISTORY = 20;
    private final Deque<ExecutedCommand> history = new ArrayDeque<>();

    public void record(String raw, long tick, boolean success) {
        this.history.addLast(new ExecutedCommand(raw == null ? "" : raw, Math.max(0L, tick), success));
        while (this.history.size() > MAX_HISTORY) {
            this.history.removeFirst();
        }
    }

    public List<ExecutedCommand> snapshot() {
        return List.copyOf(this.history);
    }

    public String statusCode() {
        return "task:command:history:size=" + this.history.size() + ":latest=" + (this.history.peekLast() == null ? "none" : this.history.peekLast().raw());
    }

    public record ExecutedCommand(String raw, long tick, boolean success) {
    }
}
