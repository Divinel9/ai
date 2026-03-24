package dev.aicompanion.mod.task.auto;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.task.CompanionTask;
import dev.aicompanion.mod.task.TaskPriority;
import dev.aicompanion.mod.task.TaskSurfaceSupport;

public final class AutoGatherTask {
    public CompanionTask create(long currentTick, String resource) {
        JsonObject params = new JsonObject();
        if (resource != null && !resource.isBlank()) {
            params.addProperty("resource", resource);
        }
        params.addProperty("amount", 1);
        return TaskSurfaceSupport.createAutoTask("AUTO_GATHER", "auto_gather", "auto_gather", params, currentTick, TaskPriority.NORMAL);
    }
}
