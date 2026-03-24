package dev.aicompanion.mod.combat.strategy;

import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.BlockPos;

public final class LureCombatStrategy {
    static final int LURE_DISTANCE_BLOCKS = 15;
    static final int LURE_SAFE_DISTANCE = 20;
    private static final int MIN_LURE_COUNT = 3;
    private static final int TERRAIN_RELIEF_COUNT = 2;

    public LurePlan lureSingleTarget(LivingEntity target, BlockPos safePos) {
        String targetType = target == null ? "unknown" : target.getType().toString();
        return new LurePlan(targetType, safePos == null ? BlockPos.ORIGIN : safePos, LURE_DISTANCE_BLOCKS, LURE_SAFE_DISTANCE);
    }

    public boolean shouldLure(int enemyCount, boolean hasAdvantageousTerrain) {
        int normalizedCount = Math.max(0, enemyCount);
        if (hasAdvantageousTerrain) {
            return normalizedCount >= TERRAIN_RELIEF_COUNT;
        }
        return normalizedCount >= MIN_LURE_COUNT;
    }

    public record LurePlan(String targetType, BlockPos safePos, int lureDistance, int safeDistance) {
    }
}
