package dev.aicompanion.mod.task.version;

import java.util.LinkedHashMap;
import java.util.Map;

public final class TaskVersionTracker {
    private static final int MAX_VERSION_HISTORY = 10;
    private final Map<String, Integer> versions = new LinkedHashMap<>();

    public void putVersion(String taskId, int version) {
        if (taskId == null || taskId.isBlank()) {
            return;
        }
        this.versions.put(taskId, Math.max(1, version));
        trim();
    }

    public boolean isCompatible(String taskId, int expectedVersion) {
        return this.versions.getOrDefault(taskId, 1) == Math.max(1, expectedVersion);
    }

    public int bumpVersion(String taskId) {
        int next = this.versions.getOrDefault(taskId, 0) + 1;
        putVersion(taskId, next);
        return next;
    }

    public Map<String, Integer> snapshot() {
        return Map.copyOf(this.versions);
    }

    public void restore(Map<String, Integer> savedVersions) {
        this.versions.clear();
        if (savedVersions == null || savedVersions.isEmpty()) {
            return;
        }
        savedVersions.forEach(this::putVersion);
    }

    public boolean isCorrupted(Map<String, Integer> savedVersions) {
        if (savedVersions == null) {
            return true;
        }
        return savedVersions.entrySet().stream()
            .anyMatch(entry -> entry.getKey() == null || entry.getKey().isBlank() || entry.getValue() == null || entry.getValue() <= 0);
    }

    private void trim() {
        while (this.versions.size() > MAX_VERSION_HISTORY) {
            String oldest = this.versions.keySet().iterator().next();
            this.versions.remove(oldest);
        }
    }
}
