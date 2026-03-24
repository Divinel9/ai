package dev.aicompanion.mod.task;

import java.util.HashMap;
import java.util.Map;

public final class TaskRollbackHandler {
    private final Map<String, Runnable> rollbackActions = new HashMap<>();

    public void registerRollback(String taskId, Runnable rollbackAction) {
        if (taskId != null && !taskId.isBlank() && rollbackAction != null) {
            this.rollbackActions.put(taskId, rollbackAction);
        }
    }

    public String rollback(String taskId) {
        Runnable rollbackAction = this.rollbackActions.get(taskId);
        if (rollbackAction == null) {
            return null;
        }
        rollbackAction.run();
        return "task:rollback:" + taskId;
    }

    public void clearRollback(String taskId) {
        this.rollbackActions.remove(taskId);
    }
}
