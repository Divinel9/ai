package dev.aicompanion.mod.task.priority;

import dev.aicompanion.mod.task.TaskPriority;

public final class PriorityRuleEngine {
    public TaskPriority resolve(boolean night, boolean combat, boolean farming) {
        if (night && combat) {
            return TaskPriority.CRITICAL;
        }
        if (combat) {
            return TaskPriority.HIGH;
        }
        if (!night && farming) {
            return TaskPriority.NORMAL;
        }
        return TaskPriority.LOW;
    }

    public TaskPriority resolve(boolean night, boolean combat, boolean farming, boolean lowHealth, boolean hungry) {
        if (lowHealth) {
            return TaskPriority.CRITICAL;
        }
        if (night && !combat && farming) {
            return TaskPriority.HIGH;
        }
        if (hungry) {
            return TaskPriority.HIGH;
        }
        return resolve(night, combat, farming);
    }
}
