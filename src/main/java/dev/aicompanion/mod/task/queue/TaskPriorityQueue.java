package dev.aicompanion.mod.task.queue;

import java.util.ArrayDeque;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Queue;
import dev.aicompanion.mod.task.TaskPriority;

public final class TaskPriorityQueue {
    private final Map<Integer, Queue<String>> byPriority = new HashMap<>();

    public void enqueue(String taskId, int priority) {
        if (taskId == null || taskId.isBlank()) {
            return;
        }
        this.byPriority.computeIfAbsent(priority, ignored -> new ArrayDeque<>()).add(taskId);
    }

    public Optional<String> dequeue() {
        return this.byPriority.keySet().stream()
            .sorted(Comparator.reverseOrder())
            .map(this.byPriority::get)
            .filter(queue -> queue != null && !queue.isEmpty())
            .findFirst()
            .map(queue -> {
                String task = queue.poll();
                cleanupEmpty();
                return task;
            });
    }

    public Optional<String> peek() {
        return this.byPriority.keySet().stream()
            .sorted(Comparator.reverseOrder())
            .map(this.byPriority::get)
            .filter(queue -> queue != null && !queue.isEmpty())
            .map(Queue::peek)
            .findFirst();
    }

    public int size() {
        return this.byPriority.values().stream().mapToInt(Queue::size).sum();
    }

    public boolean reprioritize(String taskId, TaskPriority newPriority) {
        if (taskId == null || taskId.isBlank() || newPriority == null) {
            return false;
        }
        for (Queue<String> queue : this.byPriority.values()) {
            if (queue.remove(taskId)) {
                enqueue(taskId, Math.max(0, TaskPriority.values().length - 1 - newPriority.ordinal()));
                cleanupEmpty();
                return true;
            }
        }
        return false;
    }

    private void cleanupEmpty() {
        this.byPriority.values().removeIf(Queue::isEmpty);
    }
}
