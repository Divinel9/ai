package dev.aicompanion.mod.task.auto;

import dev.aicompanion.mod.task.CompanionTask;
import dev.aicompanion.mod.task.TaskPriority;
import dev.aicompanion.mod.task.TaskRound2Support;

public final class AutoCollectEggsTask {
    public CompanionTask create(long currentTick, String target) {
        return TaskRound2Support.autoTask("AUTO_COLLECT_EGGS", "auto_collect_eggs", "target", target, currentTick, TaskPriority.NORMAL);
    }
}
