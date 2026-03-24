package dev.aicompanion.mod.task.auto;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.task.CompanionTask;
import dev.aicompanion.mod.task.TaskPriority;
import dev.aicompanion.mod.task.TaskSurfaceSupport;

public final class AutoBuildTask {
    public CompanionTask create(long currentTick, String structure) {
        JsonObject params = new JsonObject();
        if (structure != null && !structure.isBlank()) {
            params.addProperty("structure", structure);
        }
        return TaskSurfaceSupport.createAutoTask("AUTO_BUILD", "auto_build", "auto_build", params, currentTick, TaskPriority.NORMAL);
    }
}
