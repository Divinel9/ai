package dev.aicompanion.mod.task.auto;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.task.CompanionTask;
import dev.aicompanion.mod.task.TaskPriority;
import dev.aicompanion.mod.task.TaskSurfaceSupport;

public final class AutoCombatTask {
    public CompanionTask create(long currentTick, String target) {
        JsonObject params = new JsonObject();
        params.addProperty("target", target == null || target.isBlank() ? "hostile" : target);
        return TaskSurfaceSupport.createAutoTask("AUTO_COMBAT", "auto_combat", "auto_combat", params, currentTick, TaskPriority.HIGH);
    }
}
