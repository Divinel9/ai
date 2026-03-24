package dev.aicompanion.mod.ai.confidence;

public final class ConfidenceCombatDecision {
    static final double COMBAT_CONFIDENCE_THRESHOLD = 0.5D;
    static final double CONFIDENT_THRESHOLD = 0.7D;
    static final double TIMID_THRESHOLD = 0.3D;
    static final int CONFIDENT_MAX_ENEMIES = 3;
    static final int TIMID_MAX_ENEMIES = 1;
    static final int DEFAULT_MAX_ENEMIES = 2;

    public boolean shouldEngage(double confidence, int enemyCount) {
        return enemyCount <= getMaxEngageCount(confidence);
    }

    public int getMaxEngageCount(double confidence) {
        if (confidence > CONFIDENT_THRESHOLD) {
            return CONFIDENT_MAX_ENEMIES;
        }
        if (confidence < TIMID_THRESHOLD) {
            return TIMID_MAX_ENEMIES;
        }
        return DEFAULT_MAX_ENEMIES;
    }

    public boolean shouldEngageCombat(double confidence) {
        return confidence >= COMBAT_CONFIDENCE_THRESHOLD;
    }
}
