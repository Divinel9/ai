package dev.aicompanion.mod.task.learning;

import java.util.Locale;

public final class EfficiencyScoreCalculator {
    public static final float EFFICIENCY_WEIGHT_TIME = 0.4f;
    private static final float EFFICIENCY_WEIGHT_OUTPUT = 0.6f;

    public float calculateEfficiency(String taskType, int resourcesUsed, int outputGained, int ticksSpent) {
        int safeResourcesUsed = Math.max(1, resourcesUsed);
        int safeOutputGained = Math.max(0, outputGained);
        int safeTicksSpent = Math.max(1, ticksSpent);
        float outputScore = safeOutputGained / (float) safeResourcesUsed;
        float timeScore = safeOutputGained / (float) safeTicksSpent;
        float bias = normalize(taskType).contains("combat") ? 0.95f : 1.0f;
        return Math.max(0.0f, (outputScore * EFFICIENCY_WEIGHT_OUTPUT + timeScore * EFFICIENCY_WEIGHT_TIME) * bias);
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }
}
