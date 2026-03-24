package dev.aicompanion.mod.ai.confidence;

public final class MasteryMistakeReduction {
    static final int MASTERY_THRESHOLD = 10;
    static final double MASTERY_REDUCTION = 0.5D;
    static final double MIN_MISTAKE_RATE = 0.002D;
    static final int HALVING_INTERVAL = 10;

    public double getAdjustedMistakeRate(double baseRate, int experienceCount) {
        if (baseRate <= 0.0D) {
            return MIN_MISTAKE_RATE;
        }
        int halvings = Math.max(0, experienceCount / HALVING_INTERVAL);
        double adjusted = baseRate * Math.pow(0.5D, halvings);
        return Math.max(MIN_MISTAKE_RATE, adjusted);
    }

    public double getMistakeMultiplier(int experience) {
        return experience >= MASTERY_THRESHOLD ? MASTERY_REDUCTION : 1.0D;
    }
}
