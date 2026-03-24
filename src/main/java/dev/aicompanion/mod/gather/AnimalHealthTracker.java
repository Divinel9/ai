package dev.aicompanion.mod.gather;

import java.util.Locale;

final class AnimalHealthTracker {
    static final double INJURED_THRESHOLD = 0.5D;
    static final double CRITICAL_THRESHOLD = 0.2D;
    static final int HEALTH_SCORE_MAX = 100;

    enum HealthStatus { HEALTHY, INJURED, CRITICAL }

    HealthStatus checkHealth(double healthPct) {
        double normalized = Math.max(0.0D, healthPct);
        if (normalized <= CRITICAL_THRESHOLD) {
            return HealthStatus.CRITICAL;
        }
        if (normalized <= INJURED_THRESHOLD) {
            return HealthStatus.INJURED;
        }
        return HealthStatus.HEALTHY;
    }

    int calculateHealthScore(String animalId, double health, double maxHealth, boolean isFed) {
        if (maxHealth <= 0.0D) {
            return 0;
        }
        double ratio = Math.max(0.0D, Math.min(1.0D, health / maxHealth));
        int baseScore = (int) Math.round(ratio * HEALTH_SCORE_MAX);
        int feedingBonus = isFed ? 5 : -10;
        int identifierBonus = 0;
        return Math.max(0, Math.min(HEALTH_SCORE_MAX, baseScore + feedingBonus + identifierBonus));
    }

    String emitCode(String animalType, HealthStatus status) {
        HealthStatus normalized = status == null ? HealthStatus.HEALTHY : status;
        return "animal:health:type=" + (animalType == null || animalType.isBlank() ? "animal" : animalType.toLowerCase(Locale.ROOT))
            + ":status=" + normalized.name().toLowerCase(Locale.ROOT);
    }
}
