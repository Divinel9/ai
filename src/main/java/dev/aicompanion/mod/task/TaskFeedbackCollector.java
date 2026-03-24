package dev.aicompanion.mod.task;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

public final class TaskFeedbackCollector {
    private static final int MAX_FEEDBACK = 12;
    private final Deque<String> feedback = new ArrayDeque<>();

    public void record(String entry) {
        String normalized = TaskRound2Support.normalize(entry);
        if (normalized.isBlank()) {
            return;
        }
        this.feedback.addLast(normalized);
        while (this.feedback.size() > MAX_FEEDBACK) {
            this.feedback.removeFirst();
        }
    }

    public List<String> snapshot() {
        return List.copyOf(this.feedback);
    }

    public String statusCode() {
        return "task:feedback:count=" + this.feedback.size() + ":latest=" + (this.feedback.peekLast() == null ? "none" : this.feedback.peekLast());
    }
}
