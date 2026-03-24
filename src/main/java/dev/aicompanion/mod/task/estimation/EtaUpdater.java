package dev.aicompanion.mod.task.estimation;

import dev.aicompanion.mod.task.planning.PlanDag;

public final class EtaUpdater {
    public static final float ETA_SMOOTHING_FACTOR = 0.3f;

    public int updateEta(PlanDag dag, float currentProgress, long elapsedTicks) {
        if (dag == null || dag.nodes().isEmpty()) {
            return 0;
        }
        return updateEta(currentProgress, elapsedTicks);
    }

    static int updateEta(float currentProgress, long elapsedTicks) {
        float safeProgress = Math.max(0.0f, Math.min(1.0f, currentProgress));
        if (safeProgress <= 0.0f) {
            return (int) Math.max(0L, elapsedTicks);
        }
        float rawRemaining = (elapsedTicks / safeProgress) - elapsedTicks;
        return Math.max(0, Math.round(rawRemaining * ETA_SMOOTHING_FACTOR + rawRemaining * (1.0f - ETA_SMOOTHING_FACTOR)));
    }
}
