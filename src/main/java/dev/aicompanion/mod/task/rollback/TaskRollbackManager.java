package dev.aicompanion.mod.task.rollback;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

public final class TaskRollbackManager {
    public static final int MAX_CHECKPOINTS = 5;
    private final Map<String, Deque<Map<String, Object>>> checkpoints = new HashMap<>();

    public void saveCheckpoint(String taskId, Map<String, Object> state) {
        if (taskId == null || taskId.isBlank() || state == null) {
            return;
        }
        Deque<Map<String, Object>> history = this.checkpoints.computeIfAbsent(taskId, ignored -> new ArrayDeque<>());
        history.addLast(new LinkedHashMap<>(state));
        while (history.size() > MAX_CHECKPOINTS) {
            history.removeFirst();
        }
    }

    public Optional<Map<String, Object>> rollback(String taskId) {
        Deque<Map<String, Object>> history = this.checkpoints.get(taskId);
        if (history == null || history.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(Map.copyOf(history.removeLast()));
    }

    public boolean hasCheckpoint(String taskId) {
        Deque<Map<String, Object>> history = this.checkpoints.get(taskId);
        return history != null && !history.isEmpty();
    }

    public String emitCode(String taskId, int blocksRemoved) {
        String safeTaskId = taskId == null || taskId.isBlank() ? "task" : taskId;
        return "task:rollback:name=" + safeTaskId + ":blocks_removed=" + Math.max(0, blocksRemoved);
    }
}
