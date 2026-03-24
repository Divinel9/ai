package dev.aicompanion.mod.task.multitask;

import dev.aicompanion.mod.task.CompanionTask;
import java.util.List;

public final class CognitiveLoadSimulator {
    public static final float COGNITIVE_OVERLOAD_THRESHOLD = 0.8f;

    public float simulateLoad(List<CompanionTask> activeTasks) {
        if (activeTasks == null || activeTasks.isEmpty()) {
            return 0.0f;
        }
        float load = 0.0f;
        for (CompanionTask task : activeTasks) {
            if (task == null) {
                continue;
            }
            load += switch (task.priority()) {
                case CRITICAL -> 0.35f;
                case HIGH -> 0.25f;
                case NORMAL -> 0.15f;
                case LOW -> 0.10f;
            };
        }
        return Math.max(0.0f, Math.min(1.0f, load));
    }
}
