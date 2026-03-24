package dev.aicompanion.mod.task.learning;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

public final class TaskSuccessTracker {
    static final int LEARNING_WINDOW_SIZE = 50;
    static final double DEFAULT_SUCCESS_RATE = 0.5D;
    private final Map<String, int[]> results = new LinkedHashMap<>();

    public void recordResult(String actionId, boolean success) {
        if (actionId == null || actionId.isBlank()) {
            return;
        }
        int[] counts = this.results.computeIfAbsent(actionId, ignored -> new int[2]);
        counts[success ? 0 : 1]++;
    }

    public double getSuccessRate(String actionId) {
        int[] counts = this.results.get(actionId);
        if (counts == null) {
            return DEFAULT_SUCCESS_RATE;
        }
        int total = counts[0] + counts[1];
        if (total <= 0) {
            return DEFAULT_SUCCESS_RATE;
        }
        return (double) counts[0] / total;
    }

    public int sampleCount(String actionId) {
        int[] counts = this.results.get(actionId);
        return counts == null ? 0 : counts[0] + counts[1];
    }

    public float getSuccessRateFloat(String taskType) {
        return (float) getSuccessRate(taskType);
    }

    public Map<String, int[]> snapshotCounts() {
        Map<String, int[]> copy = new LinkedHashMap<>();
        this.results.forEach((key, value) -> copy.put(key, new int[]{value[0], value[1]}));
        return copy;
    }

    public Set<String> actionIds() {
        return Set.copyOf(this.results.keySet());
    }

    public String resetAll() {
        this.results.clear();
        return "learning:reset:all";
    }

    public String resetAction(String actionId) {
        if (actionId == null || actionId.isBlank()) {
            return null;
        }
        this.results.remove(actionId);
        return "learning:reset:" + actionId;
    }

    void restore(String actionId, int successCount, int failureCount) {
        this.results.put(actionId, new int[]{Math.max(0, successCount), Math.max(0, failureCount)});
    }
}
