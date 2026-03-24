package dev.aicompanion.mod.task.learning;

import java.util.Locale;

public final class MasteryThresholdManager {
    public static final int MASTERY_LEVEL_THRESHOLD = 90;
    private static final float MASTERY_SUCCESS_THRESHOLD = 0.85f;

    public boolean isMastered(String skillName, int level, float successRate) {
        int safeLevel = Math.max(0, level);
        float safeSuccessRate = Math.max(0.0f, Math.min(1.0f, successRate));
        int adjustedThreshold = normalize(skillName).contains("combat") ? MASTERY_LEVEL_THRESHOLD + 5 : MASTERY_LEVEL_THRESHOLD;
        return safeLevel >= adjustedThreshold && safeSuccessRate >= MASTERY_SUCCESS_THRESHOLD;
    }

    private static String normalize(String skillName) {
        return skillName == null ? "" : skillName.trim().toLowerCase(Locale.ROOT);
    }
}
