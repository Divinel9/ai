package dev.aicompanion.mod.task.multitask;

import dev.aicompanion.mod.task.CompanionTask;

public final class PreemptiveSwitchHandler {
    public static final int PREEMPT_PRIORITY_GAP = 2;

    public boolean shouldPreempt(CompanionTask current, CompanionTask incoming) {
        if (current == null || incoming == null) {
            return false;
        }
        return current.priority().level() - incoming.priority().level() >= PREEMPT_PRIORITY_GAP;
    }
}
