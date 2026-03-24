package dev.aicompanion.mod.task.learning;

public final class LearningRateAdapter {
    public static final double INITIAL_RATE = 0.3D;
    public static final double MATURE_RATE = 0.05D;
    public static final double NOVELTY_BOOST = 0.2D;
    public static final int ADAPTATION_INTERVAL = 500;

    public float adaptRate(String skillName, int currentLevel, int recentSuccessCount) {
        return (float) adaptRate(skillName, currentLevel, recentSuccessCount, 0.0D, 0L);
    }

    public double adaptRate(String skillName, int currentLevel, int recentSuccessCount, double noveltyScore, long ticksSinceAdaptation) {
        int safeLevel = Math.max(0, currentLevel);
        int safeSuccesses = Math.max(0, recentSuccessCount);
        double safeNovelty = Math.max(0.0D, Math.min(1.0D, noveltyScore));
        long safeTicks = Math.max(0L, ticksSinceAdaptation);

        double mastery = Math.max(0.0D, Math.min(1.0D, safeLevel / 100.0D));
        double rate = INITIAL_RATE - ((INITIAL_RATE - MATURE_RATE) * mastery);
        if (safeSuccesses >= 5) {
            rate *= 0.85D;
        }
        if (safeTicks >= ADAPTATION_INTERVAL) {
            rate *= 1.05D;
        }
        rate += safeNovelty * NOVELTY_BOOST;
        if (skillName != null && skillName.toLowerCase(java.util.Locale.ROOT).contains("combat")) {
            rate *= 1.05D;
        }
        return Math.max(MATURE_RATE, Math.min(0.5D, rate));
    }
}
