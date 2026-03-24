package dev.aicompanion.mod.combat.strategy;

import net.minecraft.block.BlockState;
import net.minecraft.registry.Registries;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public final class EnvironmentCombat {
    static final int CLIFF_MIN_HEIGHT = 5;
    static final int DEFAULT_GROUND_Y = 64;
    static final double WATER_SLOW_FACTOR = 0.6D;
    static final int SAFE_LIGHT_LEVEL = 8;
    static final String ENVIRONMENT_WATER = "water";
    static final String ENVIRONMENT_CLIFF = "cliff";
    static final String ENVIRONMENT_BARRIER = "barrier";
    static final String ENVIRONMENT_LIGHT = "light";
    static final String ENVIRONMENT_COVER = "cover";
    private static final double CLIFF_BONUS = 1.2D;
    private static final double LAVA_BONUS = 0.6D;
    private static final double WATER_PENALTY = -0.9D;
    private static final double NARROW_SPACE_BONUS = 0.8D;

    public String useEnvironment(BlockPos pos, Object world) {
        BlockPos resolved = pos == null ? BlockPos.ORIGIN : pos;
        if (resolved.getY() <= 62) {
            return ENVIRONMENT_WATER;
        }
        if (resolved.getY() >= DEFAULT_GROUND_Y + CLIFF_MIN_HEIGHT) {
            return ENVIRONMENT_CLIFF;
        }
        if (world instanceof World minecraftWorld) {
            BlockState state = minecraftWorld.getBlockState(resolved);
            String blockName = Registries.BLOCK.getId(state.getBlock()).getPath();
            if (blockName.contains("door") || blockName.contains("fence") || blockName.contains("wall")) {
                return ENVIRONMENT_BARRIER;
            }
            if (minecraftWorld.getLightLevel(resolved) < SAFE_LIGHT_LEVEL) {
                return ENVIRONMENT_LIGHT;
            }
        }
        if (world instanceof EnvironmentHints hints && hints.nearBarrier()) {
            return ENVIRONMENT_BARRIER;
        }
        if (world instanceof EnvironmentHints hints && hints.lightLevel() < SAFE_LIGHT_LEVEL) {
            return ENVIRONMENT_LIGHT;
        }
        return ENVIRONMENT_COVER;
    }

    public boolean shouldUseBarrierCover(boolean hasDoor, boolean hasFence) {
        return hasDoor || hasFence;
    }

    public boolean shouldPlaceTorch(int lightLevel) {
        return lightLevel < SAFE_LIGHT_LEVEL;
    }

    public double evaluateEnvironment(boolean nearCliff, boolean nearLava, boolean nearWater, boolean inNarrowSpace) {
        double score = 0.0D;
        if (nearCliff) {
            score += CLIFF_BONUS;
        }
        if (nearLava) {
            score += LAVA_BONUS;
        }
        if (nearWater) {
            score += WATER_PENALTY;
        }
        if (inNarrowSpace) {
            score += NARROW_SPACE_BONUS;
        }
        return score;
    }

    public record EnvironmentHints(boolean nearBarrier, int lightLevel) {
    }
}
