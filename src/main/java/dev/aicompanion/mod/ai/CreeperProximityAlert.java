package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.ai.emotion.EmotionState;
import dev.aicompanion.mod.ai.personality.PersonalityRiskThreshold;
import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.entity.mob.CreeperEntity;

import java.util.Comparator;
import java.util.List;

public final class CreeperProximityAlert {
    private static final double BASE_ALERT_RANGE = 10.0D;
    private static final double MIN_ALERT_RANGE = 6.0D;
    private static final double MAX_ALERT_RANGE = 14.0D;
    private static final double DANGER_DISTANCE_BUFFER = 2.0D;
    private static final double LOW_CONFIDENCE_ALERT_RANGE_BONUS = 2.0D;
    private static final double HIGH_CONFIDENCE_ALERT_RANGE_PENALTY = 1.0D;
    private static final double URGENT_DISTANCE_RATIO = 0.65D;
    private static final int COOLDOWN_TICKS = 40;
    private static final int URGENT_COOLDOWN_TICKS = 20;
    private static final String SUMMARY_PREFIX = "alert:creeper:distance=";
    private static final String URGENCY_SUFFIX = ":urgency=";
    private static final String DECISION_URGENT = "danger:creeper:regroup";
    private static final String DECISION_TRACK = "alert:creeper:track";
    private final PersonalityRiskThreshold personalityRiskThreshold = new PersonalityRiskThreshold();
    private int cooldown;

    public void tick(CompanionEntity companion) {
        if (this.cooldown > 0) { this.cooldown--; return; }
        if (companion.getWorld().isClient()) return;
        double alertRange = alertRange(companion);
        List<CreeperEntity> creepers = companion.getWorld().getEntitiesByClass(
            CreeperEntity.class,
            companion.getBoundingBox().expand(alertRange),
            companion::canSee);
        if (creepers.isEmpty()) {
            return;
        }
        CreeperEntity nearest = creepers.stream()
            .min(Comparator.comparingDouble(companion::squaredDistanceTo))
            .orElse(null);
        if (nearest == null) {
            return;
        }
        double distance = companion.distanceTo(nearest);
        boolean urgent = isUrgent(companion, distance, alertRange);
        EmotionState targetEmotion = urgent ? EmotionState.AFRAID : EmotionState.ALERT;
        companion.getEmotionController().requestTransition(targetEmotion, "creeper_proximity", companion.getWorld().getTime());
        companion.getBehaviorSettings().setRequestedRecoveryMode(urgent ? "regroup" : companion.getBehaviorSettings().getRequestedRecoveryMode());
        companion.getBehaviorSettings().setLastAutonomousDecision(urgent ? DECISION_URGENT : DECISION_TRACK);
        companion.getBehaviorSettings().setLastWorkCycleSummary(summaryCode(distance, urgent));
        this.cooldown = urgent ? URGENT_COOLDOWN_TICKS : COOLDOWN_TICKS;
    }

    private double alertRange(CompanionEntity companion) {
        int dangerDistance = this.personalityRiskThreshold.getDangerBlockDistance(companion.getOperationalPersonalityType());
        double confidence = companion.getConfidenceTracker().getConfidence();
        double alertRange = BASE_ALERT_RANGE + Math.max(0, dangerDistance - 4) + confidenceAdjustment(confidence);
        return Math.max(MIN_ALERT_RANGE, Math.min(MAX_ALERT_RANGE, alertRange));
    }

    private boolean isUrgent(CompanionEntity companion, double distance, double alertRange) {
        double urgentDistance = Math.max(
            this.personalityRiskThreshold.getDangerBlockDistance(companion.getOperationalPersonalityType()),
            (alertRange * URGENT_DISTANCE_RATIO) - DANGER_DISTANCE_BUFFER
        );
        return distance <= urgentDistance;
    }

    private double confidenceAdjustment(double confidence) {
        if (confidence <= 0.3D) {
            return LOW_CONFIDENCE_ALERT_RANGE_BONUS;
        }
        if (confidence >= 0.8D) {
            return -HIGH_CONFIDENCE_ALERT_RANGE_PENALTY;
        }
        return 0.0D;
    }

    private String summaryCode(double distance, boolean urgent) {
        return SUMMARY_PREFIX + (int) Math.max(0.0D, Math.floor(distance))
            + URGENCY_SUFFIX + (urgent ? "high" : "medium");
    }
}
