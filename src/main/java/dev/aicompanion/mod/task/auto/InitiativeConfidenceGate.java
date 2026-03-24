package dev.aicompanion.mod.task.auto;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

public final class InitiativeConfidenceGate {
    public static final boolean LEVEL_0_BLOCK_ALL = true;
    public static final double LEVEL_1_MIN_CONFIDENCE = 0.9D;
    public static final double LEVEL_2_MIN_CONFIDENCE = 0.7D;
    public static final double LEVEL_3_MIN_CONFIDENCE = 0.4D;
    private static final int DEFAULT_AUTONOMY_LEVEL = 2;
    private static final int MAX_AUTONOMY_LEVEL = 4;
    private static final long LEVEL_CHANGE_COOLDOWN = 100L;
    private static final double RISK_WEIGHT = 0.6D;
    private final Map<UUID, Integer> autonomyLevels = new LinkedHashMap<>();
    private final Map<UUID, Long> lastChangeTicks = new LinkedHashMap<>();

    public boolean shouldTakeInitiative(float confidenceLevel, float actionRisk) {
        return shouldTakeInitiative(3, confidenceLevel, actionRisk);
    }

    public boolean shouldTakeInitiative(UUID playerId, double confidenceLevel, double actionRisk, long currentTick) {
        return shouldTakeInitiative(getAutonomyLevel(playerId), confidenceLevel, actionRisk)
            && !isCoolingDown(playerId, currentTick);
    }

    public boolean shouldTakeInitiative(int autonomyLevel, double confidenceLevel, double actionRisk) {
        double safeConfidence = Math.max(0.0D, Math.min(1.0D, confidenceLevel));
        double safeRisk = Math.max(0.0D, Math.min(1.0D, actionRisk));
        double threshold = switch (Math.max(0, autonomyLevel)) {
            case 0 -> LEVEL_0_BLOCK_ALL ? 2.0D : LEVEL_3_MIN_CONFIDENCE;
            case 1 -> LEVEL_1_MIN_CONFIDENCE;
            case 2 -> LEVEL_2_MIN_CONFIDENCE;
            default -> LEVEL_3_MIN_CONFIDENCE;
        };
        return safeConfidence >= threshold && safeConfidence >= safeRisk * RISK_WEIGHT;
    }

    public int getAutonomyLevel(UUID playerId) {
        if (playerId == null) {
            return DEFAULT_AUTONOMY_LEVEL;
        }
        return this.autonomyLevels.getOrDefault(playerId, DEFAULT_AUTONOMY_LEVEL);
    }

    public boolean setAutonomyLevel(UUID playerId, int level, long currentTick) {
        if (playerId == null || isCoolingDown(playerId, currentTick)) {
            return false;
        }
        this.autonomyLevels.put(playerId, Math.max(0, Math.min(MAX_AUTONOMY_LEVEL, level)));
        this.lastChangeTicks.put(playerId, currentTick);
        return true;
    }

    private boolean isCoolingDown(UUID playerId, long currentTick) {
        if (playerId == null) {
            return false;
        }
        return currentTick - this.lastChangeTicks.getOrDefault(playerId, Long.MIN_VALUE / 2) < LEVEL_CHANGE_COOLDOWN;
    }
}
