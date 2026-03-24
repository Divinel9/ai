package dev.aicompanion.mod.task.multitask;

import dev.aicompanion.mod.task.CompanionTask;
import java.util.List;

public final class EmergencyPreemptionHandler {
    public static final boolean EMERGENCY_SAVE_STATE = true;

    public void preemptAll(List<CompanionTask> activeTasks, CompanionTask emergencyTask) {
        if (activeTasks == null || emergencyTask == null) {
            return;
        }
        long tick = emergencyTask.createdAt();
        for (CompanionTask task : activeTasks) {
            if (task != null && !task.isTerminal()) {
                task.markBlocked(tick, "emergency_preempted");
            }
        }
    }
}
