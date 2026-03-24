package dev.aicompanion.mod.gather;

import java.util.Optional;
import java.util.Set;
import net.minecraft.block.BlockState;
import net.minecraft.registry.Registries;
import net.minecraft.util.math.BlockPos;

public final class SnowMovementPolicy {
    private static final Set<String> SNOW_BLOCK_TYPES = Set.of("snow", "snow_block", "powder_snow");
    static final float SNOW_SPEED_PENALTY = 0.8F;
    static final int SNOW_CLEAR_RADIUS = 3;

    private SnowMovementPolicy() {
    }

    public static boolean isInSnow(BlockState belowBlock) {
        if (belowBlock == null) {
            return false;
        }
        return SNOW_BLOCK_TYPES.contains(Registries.BLOCK.getId(belowBlock.getBlock()).getPath());
    }

    public static boolean isPowderSnow(BlockState belowBlock) {
        return belowBlock != null && "powder_snow".equals(Registries.BLOCK.getId(belowBlock.getBlock()).getPath());
    }

    public static Optional<String> getMovementWarning(BlockState belowBlock) {
        if (isPowderSnow(belowBlock)) {
            return Optional.of("env:surface:powder_snow_danger");
        }
        if (isInSnow(belowBlock)) {
            return Optional.of("env:surface:snow_slow");
        }
        return Optional.empty();
    }

    public static Optional<String> handleSnowAccumulation(boolean isSnowing, BlockPos currentPos) {
        if (!isSnowing || currentPos == null) {
            return Optional.empty();
        }
        return Optional.of("env:snow:accumulation:penalty=" + SNOW_SPEED_PENALTY + ":radius=" + SNOW_CLEAR_RADIUS);
    }
}
