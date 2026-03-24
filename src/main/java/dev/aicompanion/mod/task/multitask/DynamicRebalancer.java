package dev.aicompanion.mod.task.multitask;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.task.CompanionTask;
import dev.aicompanion.mod.task.TaskPriority;
import java.util.List;
import net.minecraft.server.world.ServerWorld;

public final class DynamicRebalancer {
    public static final int REBALANCE_TRIGGER_INTERVAL = 100;

    public void rebalance(List<CompanionTask> tasks, CompanionEntity companion, ServerWorld world) {
        if (tasks == null || tasks.isEmpty()) {
            return;
        }
        boolean combatPressure = companion != null && companion.getHealth() < companion.getMaxHealth() * 0.5f;
        for (CompanionTask task : tasks) {
            if (task == null) {
                continue;
            }
            if (combatPressure && task.actionId().toLowerCase(java.util.Locale.ROOT).contains("combat")) {
                task.setPriority(TaskPriority.CRITICAL);
            } else if (task.priority() == null) {
                task.setPriority(TaskPriority.NORMAL);
            }
        }
    }
}
