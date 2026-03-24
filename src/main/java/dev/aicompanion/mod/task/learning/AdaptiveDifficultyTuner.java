package dev.aicompanion.mod.task.learning;

import java.util.Locale;

public final class AdaptiveDifficultyTuner {
    public static final double EASY_SUCCESS_RATE = 0.95D;
    public static final double HARD_SUCCESS_RATE = 0.3D;
    public static final double OPTIMAL_SUCCESS_RATE = 0.7D;
    public static final double ADJUSTMENT_STEP = 0.1D;
    private static final double MIN_DIFFICULTY = 0.25D;
    private static final double MAX_DIFFICULTY = 1.75D;
    private static final double ADVANCED_LEVEL_THRESHOLD = 60.0D;

    public float tuneDifficulty(String skillName, int level, float recentSuccessRate) {
        return (float) tuneDifficulty(skillName, level, recentSuccessRate, null);
    }

    public double tuneDifficulty(String skillName, int level, double recentSuccessRate, CompetencySelfAssessor.CompetencyReport report) {
        double safeSuccessRate = clamp(recentSuccessRate, 0.0D, 1.0D);
        double difficulty = 1.0D;
        if (safeSuccessRate >= EASY_SUCCESS_RATE) {
            difficulty += ADJUSTMENT_STEP * 2.0D;
        } else if (safeSuccessRate > OPTIMAL_SUCCESS_RATE) {
            difficulty += ADJUSTMENT_STEP;
        } else if (safeSuccessRate <= HARD_SUCCESS_RATE) {
            difficulty -= ADJUSTMENT_STEP * 2.0D;
        } else if (safeSuccessRate < OPTIMAL_SUCCESS_RATE) {
            difficulty -= ADJUSTMENT_STEP;
        }
        if (normalize(skillName).contains("combat") && level >= ADVANCED_LEVEL_THRESHOLD) {
            difficulty += 0.05D;
        } else if (level >= ADVANCED_LEVEL_THRESHOLD) {
            difficulty += 0.03D;
        }
        if (report != null && report.averageLevel() >= ADVANCED_LEVEL_THRESHOLD) {
            difficulty += 0.05D;
        }
        return clamp(difficulty, MIN_DIFFICULTY, MAX_DIFFICULTY);
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    private static String normalize(String skillName) {
        return skillName == null ? "" : skillName.trim().toLowerCase(Locale.ROOT);
    }
}
