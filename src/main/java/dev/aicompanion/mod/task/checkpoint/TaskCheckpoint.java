package dev.aicompanion.mod.task.checkpoint;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

public final class TaskCheckpoint {
    public static final int CHECKPOINT_INTERVAL = 50;
    private final Map<String, Integer> lastStep = new LinkedHashMap<>();

    public boolean shouldCheckpoint(int currentStep) {
        return currentStep > 0 && currentStep % CHECKPOINT_INTERVAL == 0;
    }

    public void save(String taskId, int step) {
        if (taskId == null || taskId.isBlank()) {
            return;
        }
        this.lastStep.put(taskId, Math.max(0, step));
    }

    public Optional<Integer> getLastStep(String taskId) {
        return Optional.ofNullable(this.lastStep.get(taskId));
    }

    public String emitCode(String taskId, int step) {
        String safeTaskId = taskId == null || taskId.isBlank() ? "task" : taskId;
        return "task:checkpoint:name=" + safeTaskId + ":step=" + Math.max(0, step);
    }
}
