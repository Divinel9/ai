package dev.aicompanion.mod.task.learning;

import java.util.HashMap;
import java.util.Map;

public final class LearnedRecoveryStrategy {
    public String choose(boolean hasPotion, boolean hasFood) {
        if (hasPotion) {
            return "potion";
        }
        if (hasFood) {
            return "food";
        }
        return "wait";
    }

    private final Map<String, double[]> recoveryStats = new HashMap<>();

    public void recordRecovery(String method, boolean wasSuccessful, double healthRegained) {
        if (method == null || method.isBlank()) {
            return;
        }
        double[] stats = this.recoveryStats.computeIfAbsent(method, ignored -> new double[3]);
        stats[0] += 1.0D;
        if (wasSuccessful) {
            stats[1] += 1.0D;
        }
        stats[2] += Math.max(0.0D, healthRegained);
    }

    public String getBestRecovery() {
        return this.recoveryStats.entrySet().stream()
            .max((left, right) -> Double.compare(score(right.getValue()), score(left.getValue())))
            .map(Map.Entry::getKey)
            .orElse("wait");
    }

    public boolean shouldUsePotion(double health, boolean hasPotion) {
        return hasPotion && health <= 8.0D;
    }

    private static double score(double[] stats) {
        double attempts = stats[0] <= 0.0D ? 1.0D : stats[0];
        return (stats[1] / attempts) + (stats[2] / attempts / 20.0D);
    }
}
