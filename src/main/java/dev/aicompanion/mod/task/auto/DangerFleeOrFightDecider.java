package dev.aicompanion.mod.task.auto;

import dev.aicompanion.mod.entity.CompanionEntity;

public final class DangerFleeOrFightDecider {
    public static final double FIGHT_CONFIDENCE_THRESHOLD = 0.6D;
    public static final double FLEE_HEALTH_THRESHOLD = 8.0D;
    private static final double PERSONALITY_AGGRESSION_WEIGHT = 0.3D;
    private static final int HIDE_THREAT_THRESHOLD = 85;
    private static final int FIGHT_THREAT_THRESHOLD = 45;

    public DecisionType decide(CompanionEntity companion, int threatScore, float healthPercent) {
        return decide(companion, threatScore, (double) healthPercent);
    }

    public DecisionType decide(CompanionEntity companion, int threatScore, double healthPercent) {
        int safeThreat = Math.max(0, Math.min(100, threatScore));
        double normalizedHealth = Math.max(0.0D, Math.min(1.0D, healthPercent));
        double absoluteHealth = companion == null ? normalizedHealth * 20.0D : companion.getHealth();
        if (absoluteHealth <= FLEE_HEALTH_THRESHOLD) {
            return DecisionType.FLEE;
        }
        double aggressionBias = companion != null && companion.isInCombat() ? PERSONALITY_AGGRESSION_WEIGHT : 0.0D;
        double fightConfidence = (normalizedHealth * 0.6D) + ((100 - safeThreat) / 100.0D * 0.4D) + aggressionBias;
        if (safeThreat >= HIDE_THREAT_THRESHOLD && fightConfidence < FIGHT_CONFIDENCE_THRESHOLD) {
            return DecisionType.HIDE;
        }
        if (safeThreat >= FIGHT_THREAT_THRESHOLD && fightConfidence >= FIGHT_CONFIDENCE_THRESHOLD) {
            return DecisionType.FIGHT;
        }
        return companion != null && companion.isInCombat() ? DecisionType.FIGHT : DecisionType.FLEE;
    }

    public enum DecisionType {
        FLEE,
        FIGHT,
        HIDE
    }
}
