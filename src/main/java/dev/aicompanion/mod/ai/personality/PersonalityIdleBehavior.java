package dev.aicompanion.mod.ai.personality;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Random;

public final class PersonalityIdleBehavior {
    static final double BRAVE_SCAN_MULTIPLIER = 2.0D;
    static final double CAUTIOUS_MAX_PLAYER_DISTANCE = 8.0D;
    static final int CAUTIOUS_NEW_AREA_PAUSE = 30;
    static final double CURIOUS_WANDER_MULTIPLIER = 2.0D;
    static final double CURIOUS_WANDER_RADIUS_MULTIPLIER = 1.5D;
    static final double LOYAL_MAX_FOLLOW_DISTANCE = 5.0D;
    static final long BRAVE_FATIGUE_TICKS = 700L;
    static final long CAUTIOUS_FATIGUE_TICKS = 500L;

    public enum PreferredAction {
        COMBAT,
        EXPLORE,
        FOLLOW,
        WAIT
    }

    public String selectIdleAction(PersonalityType type, Random rng) {
        Map<String, Double> weights = getIdleWeights(type);
        double roll = (rng == null ? new Random(0L) : rng).nextDouble();
        double cumulative = 0.0D;
        for (Map.Entry<String, Double> entry : weights.entrySet()) {
            cumulative += entry.getValue();
            if (roll <= cumulative) return entry.getKey();
        }
        return weights.keySet().iterator().next();
    }

    public Map<String, Double> getIdleWeights(PersonalityType type) {
        LinkedHashMap<String, Double> weights = new LinkedHashMap<>();
        switch (type == null ? PersonalityType.CURIOUS : type) {
            case CURIOUS -> { weights.put("idle:explore", 0.6D); weights.put("idle:observe", 0.3D); weights.put("idle:wait", 0.1D); }
            case CAUTIOUS -> { weights.put("idle:wait", 0.6D); weights.put("idle:observe", 0.3D); weights.put("idle:explore", 0.1D); }
            case BRAVE -> { weights.put("idle:patrol", 0.5D); weights.put("idle:explore", 0.3D); weights.put("idle:wait", 0.2D); }
            case LOYAL -> { weights.put("idle:follow", 0.6D); weights.put("idle:wait", 0.3D); weights.put("idle:observe", 0.1D); }
        }
        return Map.copyOf(weights);
    }

    public double getWanderFrequencyMultiplier(PersonalityType type) {
        return switch (type == null ? PersonalityType.CURIOUS : type) {
            case CURIOUS -> CURIOUS_WANDER_MULTIPLIER;
            case CAUTIOUS -> 0.5D;
            case LOYAL -> 0.3D;
            case BRAVE -> 1.2D;
        };
    }

    public double getExploreRangeMultiplier(PersonalityType type) {
        return getWanderRadiusMultiplier(type);
    }

    public double getHostileScanFrequency(PersonalityType type) {
        return type == PersonalityType.BRAVE ? BRAVE_SCAN_MULTIPLIER : 1.0D;
    }

    public double getMaxPlayerDistance(PersonalityType type) {
        return type == PersonalityType.CAUTIOUS ? CAUTIOUS_MAX_PLAYER_DISTANCE : 16.0D;
    }

    public int getNewAreaPauseTicks(PersonalityType type) {
        return type == PersonalityType.CAUTIOUS ? CAUTIOUS_NEW_AREA_PAUSE : 0;
    }

    public double getWanderRadiusMultiplier(PersonalityType type) {
        return type == PersonalityType.CURIOUS ? CURIOUS_WANDER_RADIUS_MULTIPLIER : 1.0D;
    }

    public boolean shouldApproachNewEntity(PersonalityType type) {
        return type == PersonalityType.CURIOUS;
    }

    public double getFollowDistance(PersonalityType type) {
        return type == PersonalityType.LOYAL ? LOYAL_MAX_FOLLOW_DISTANCE : 8.0D;
    }

    public PreferredAction getPreferredAction(PersonalityType type) {
        return switch (type == null ? PersonalityType.CURIOUS : type) {
            case CURIOUS -> PreferredAction.EXPLORE;
            case BRAVE -> PreferredAction.COMBAT;
            case LOYAL -> PreferredAction.FOLLOW;
            case CAUTIOUS -> PreferredAction.WAIT;
        };
    }

    public long getFatigueResistanceTicks(PersonalityType type) {
        return switch (type == null ? PersonalityType.CURIOUS : type) {
            case BRAVE -> BRAVE_FATIGUE_TICKS;
            case CAUTIOUS -> CAUTIOUS_FATIGUE_TICKS;
            case CURIOUS, LOYAL -> 600L;
        };
    }

    public String idleStatus(PersonalityType type) {
        return "personality:idle:" + getPreferredAction(type).name().toLowerCase();
    }
}
