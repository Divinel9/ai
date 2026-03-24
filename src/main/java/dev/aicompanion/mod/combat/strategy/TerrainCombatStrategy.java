package dev.aicompanion.mod.combat.strategy;

import net.minecraft.util.math.BlockPos;

public final class TerrainCombatStrategy {
    static final int HIGH_GROUND_SEARCH_RADIUS = 8;
    static final int MIN_HEIGHT_ADVANTAGE = 2;
    static final int LAVA_SAFE_DISTANCE_DEFAULT = 5;
    static final int LAVA_SAFE_DISTANCE_FIRE_RES = 1;
    static final double WITHER_ARENA_HEIGHT = 3.0D;
    static final double WITHER_ARENA_MIN_LENGTH = 20.0D;
    static final double BED_EXPLOSION_RANGE = 5.0D;
    static final double BED_EXPLOSION_DAMAGE = 100.0D;
    private static final String ADVANTAGE_HIGH_GROUND = "high_ground";
    private static final String ADVANTAGE_CAVE_CHOKE = "cave_choke";
    private static final String ADVANTAGE_WATER_DISENGAGE = "water_disengage";
    private static final String ADVANTAGE_NEUTRAL = "neutral";

    public BlockPos findHighGround(BlockPos currentPos, int searchRadius) {
        BlockPos origin = currentPos == null ? BlockPos.ORIGIN : currentPos;
        return origin.add(0, MIN_HEIGHT_ADVANTAGE, Math.max(searchRadius, HIGH_GROUND_SEARCH_RADIUS));
    }

    public boolean canFightNearLava(boolean hasFireResistance) {
        return hasFireResistance;
    }

    public BossArenaPlan findWitherArenaPosition() {
        return new BossArenaPlan(new BlockPos(0, 32, 0), (int) WITHER_ARENA_HEIGHT, (int) WITHER_ARENA_MIN_LENGTH);
    }

    public BedExplosionPlan planBedExplosionAttack(double distToDragon) {
        double placementDistance = Math.min(BED_EXPLOSION_RANGE, Math.max(1.0D, distToDragon - 1.0D));
        double selfDamageRisk = distToDragon <= BED_EXPLOSION_RANGE ? 0.8D : 0.2D;
        return new BedExplosionPlan(placementDistance, BED_EXPLOSION_DAMAGE, selfDamageRisk);
    }

    public String selectTerrainAdvantage(boolean isHighGround, boolean isInWater, boolean isInCave) {
        if (isHighGround) {
            return ADVANTAGE_HIGH_GROUND;
        }
        if (isInWater) {
            return ADVANTAGE_WATER_DISENGAGE;
        }
        if (isInCave) {
            return ADVANTAGE_CAVE_CHOKE;
        }
        return ADVANTAGE_NEUTRAL;
    }

    public record BossArenaPlan(BlockPos anchor, int height, int minLength) {
    }

    public record BedExplosionPlan(double placementDistance, double expectedDamage, double selfDamageRisk) {
    }
}
