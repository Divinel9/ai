package dev.aicompanion.mod.task.multitask;

import java.util.HashMap;
import java.util.Map;

public final class SharedResourceLockManager {
    public static final int LOCK_TIMEOUT_TICKS = 200;
    private final Map<String, String> owners = new HashMap<>();

    public boolean tryLock(String resourceId, String taskId) {
        if (resourceId == null || resourceId.isBlank() || taskId == null || taskId.isBlank()) {
            return false;
        }
        String owner = this.owners.get(resourceId);
        if (owner == null || owner.equals(taskId)) {
            this.owners.put(resourceId, taskId);
            return true;
        }
        return false;
    }

    public void unlock(String resourceId, String taskId) {
        if (resourceId == null || taskId == null) {
            return;
        }
        if (taskId.equals(this.owners.get(resourceId))) {
            this.owners.remove(resourceId);
        }
    }
}
