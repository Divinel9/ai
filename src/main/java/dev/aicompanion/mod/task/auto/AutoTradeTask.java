package dev.aicompanion.mod.task.auto;

import dev.aicompanion.mod.task.CompanionTask;
import dev.aicompanion.mod.task.TaskPriority;
import dev.aicompanion.mod.task.TaskRound2Support;

public final class AutoTradeTask {
    public CompanionTask create(long currentTick, String target) {
        return TaskRound2Support.autoTask("AUTO_TRADE", "auto_trade", "target", target, currentTick, TaskPriority.NORMAL);
    }
}
