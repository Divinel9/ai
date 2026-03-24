package dev.aicompanion.mod.task.learning;

import java.util.Locale;

public final class QualityScoreCalculator {
    public static final float QUALITY_ERROR_PENALTY = 0.1f;

    public float calculateQuality(String taskType, float completionPercent, int errorCount, float satisfactionScore) {
        float safeCompletion = Math.max(0.0f, Math.min(1.0f, completionPercent));
        int safeErrorCount = Math.max(0, errorCount);
        float safeSatisfaction = Math.max(0.0f, Math.min(1.0f, satisfactionScore));
        float base = safeCompletion * 0.6f + safeSatisfaction * 0.4f;
        float penalized = base - safeErrorCount * QUALITY_ERROR_PENALTY;
        if (normalize(taskType).contains("build")) {
            penalized += 0.05f;
        }
        return Math.max(0.0f, Math.min(1.0f, penalized));
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }
}
