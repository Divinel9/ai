package dev.aicompanion.mod.task.learning;

public final class ForgettingCurveSimulator {
    public static final long FORGETTING_HALF_LIFE_TICKS = 72000L;
    public static final double FORGETTING_RATE = 0.01D;
    public static final double REINFORCEMENT_BOOST = 0.3D;
    public static final double MIN_CONFIDENCE_BEFORE_FORGET = 0.05D;

    public int applyForgetting(String skillName, int currentLevel, long ticksSinceLastUse) {
        return applyForgetting(skillName, currentLevel, ticksSinceLastUse, 0);
    }

    public int applyForgetting(String skillName, int currentLevel, long ticksSinceLastUse, int reinforcementCount) {
        int safeLevel = Math.max(0, currentLevel);
        long safeTicks = Math.max(0L, ticksSinceLastUse);
        if (safeLevel == 0 || safeTicks <= 0L) {
            return safeLevel;
        }
        double retention = retentionFor(1.0D, safeTicks, reinforcementCount);
        if (retention <= MIN_CONFIDENCE_BEFORE_FORGET) {
            return 0;
        }
        return Math.max(0, (int) Math.round(safeLevel * retention));
    }

    public double decayConfidence(double confidence, long ticksSinceLastUse, int reinforcementCount) {
        double safeConfidence = Math.max(0.0D, Math.min(1.0D, confidence));
        if (safeConfidence <= MIN_CONFIDENCE_BEFORE_FORGET) {
            return 0.0D;
        }
        double retention = retentionFor(safeConfidence, ticksSinceLastUse, reinforcementCount);
        return retention <= MIN_CONFIDENCE_BEFORE_FORGET ? 0.0D : retention;
    }

    private double retentionFor(double confidence, long ticksSinceLastUse, int reinforcementCount) {
        long safeTicks = Math.max(0L, ticksSinceLastUse);
        int safeReinforcement = Math.max(0, reinforcementCount);
        double periods = safeTicks / (double) FORGETTING_HALF_LIFE_TICKS;
        double reinforcementDivisor = 1.0D + (safeReinforcement * REINFORCEMENT_BOOST);
        double retention = confidence * Math.exp(-(periods * FORGETTING_RATE) / reinforcementDivisor);
        return Math.max(0.0D, Math.min(1.0D, retention));
    }
}
