package dev.aicompanion.mod.task.multitask;

import dev.aicompanion.mod.task.CompanionTask;
import dev.aicompanion.mod.task.TaskPriority;
import java.util.List;

public final class TaskAgingManager {
    public static final int AGING_RATE_PER_1000_TICKS = 1;

    public void applyAging(List<CompanionTask> tasks, long currentTick) {
        if (tasks == null || tasks.isEmpty()) {
            return;
        }
        for (CompanionTask task : tasks) {
            if (task == null || task.isTerminal()) {
                continue;
            }
            long age = Math.max(0L, currentTick - task.createdAt());
            if (age < 1000L) {
                continue;
            }
            int levels = (int) (age / 1000L) * AGING_RATE_PER_1000_TICKS;
            TaskPriority target = switch (Math.max(0, task.priority().level() - levels)) {
                case 0 -> TaskPriority.CRITICAL;
                case 1 -> TaskPriority.HIGH;
                case 2 -> TaskPriority.NORMAL;
                default -> TaskPriority.LOW;
            };
            task.setPriority(target);
        }
    }
}
