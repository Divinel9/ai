package dev.aicompanion.mod.task.multitask;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public final class TaskCommunicationChannel {
    public static final int CHANNEL_BUFFER_SIZE = 20;
    private final Map<String, Deque<String>> inboxes = new HashMap<>();

    public void send(String fromTaskId, String toTaskId, String message) {
        if (toTaskId == null || toTaskId.isBlank() || message == null || message.isBlank()) {
            return;
        }
        Deque<String> inbox = this.inboxes.computeIfAbsent(toTaskId, ignored -> new ArrayDeque<>());
        inbox.addLast((fromTaskId == null ? "unknown" : fromTaskId) + ":" + message);
        while (inbox.size() > CHANNEL_BUFFER_SIZE) {
            inbox.removeFirst();
        }
    }

    public Optional<String> receive(String taskId) {
        if (taskId == null || taskId.isBlank()) {
            return Optional.empty();
        }
        Deque<String> inbox = this.inboxes.get(taskId);
        return inbox == null || inbox.isEmpty() ? Optional.empty() : Optional.ofNullable(inbox.removeFirst());
    }
}
