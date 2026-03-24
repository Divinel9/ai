package dev.aicompanion.mod.task.resource;

import java.util.LinkedHashMap;
import java.util.Map;

public final class TaskResourceReserver {
    private final Map<String, String> reservations = new LinkedHashMap<>();

    public boolean reserve(String resource, String taskId) {
        if (resource == null || resource.isBlank() || taskId == null || taskId.isBlank()) {
            return false;
        }
        if (this.reservations.containsKey(resource) && !taskId.equals(this.reservations.get(resource))) {
            return false;
        }
        this.reservations.put(resource, taskId);
        return true;
    }

    public void release(String resource, String taskId) {
        if (resource == null || resource.isBlank() || taskId == null || taskId.isBlank()) {
            return;
        }
        if (taskId.equals(this.reservations.get(resource))) {
            this.reservations.remove(resource);
        }
    }
}
