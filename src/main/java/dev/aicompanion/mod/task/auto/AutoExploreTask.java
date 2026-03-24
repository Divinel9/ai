package dev.aicompanion.mod.task.auto;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.task.CompanionTask;
import dev.aicompanion.mod.task.TaskPriority;
import dev.aicompanion.mod.task.TaskSurfaceSupport;

public final class AutoExploreTask {
    public CompanionTask create(long currentTick, String target) {
        JsonObject params = new JsonObject();
        if (target != null && !target.isBlank()) {
            params.addProperty("target", target);
        }
        return TaskSurfaceSupport.createAutoTask("AUTO_EXPLORE", "auto_explore", "auto_explore", params, currentTick, TaskPriority.LOW);
    }
}
