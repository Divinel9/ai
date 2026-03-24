package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.block.Blocks;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public final class SurvivalTemperatureManager {
    private static final int LAVA_PROXIMITY_RANGE = 4;
    private static final int TICK_INTERVAL = 20;
    private int tickCounter;

    public String tick(CompanionEntity companion) {
        try {
            this.tickCounter++;
            if (this.tickCounter % TICK_INTERVAL != 0) {
                return "temperature:skip";
            }

            World world = companion.getWorld();
            BlockPos pos = companion.getBlockPos();

            if (world.getDimension().ultrawarm()) {
                if (!companion.hasStatusEffect(StatusEffects.FIRE_RESISTANCE)) {
                    return "temperature:nether:suggest_fire_resistance";
                }
                return "temperature:nether:protected";
            }

            if (companion.isFrozen()) {
                return "temperature:freezing:escape_powder_snow";
            }

            if (world.getBlockState(pos).isOf(Blocks.POWDER_SNOW)
                || world.getBlockState(pos.down()).isOf(Blocks.POWDER_SNOW)) {
                return "temperature:powder_snow:suggest_leather_boots";
            }

            int nearbyLava = countNearbyLava(world, pos);
            if (nearbyLava > 0) {
                return "temperature:lava_proximity:" + nearbyLava + ":warning";
            }

            int nearbyFire = countNearbyFire(world, pos);
            if (nearbyFire > 3) {
                return "temperature:fire_proximity:" + nearbyFire + ":warning";
            }

            return "temperature:normal";
        } catch (Exception e) {
            return "temperature:error";
        }
    }

    private int countNearbyLava(World world, BlockPos center) {
        int count = 0;
        for (int dx = -LAVA_PROXIMITY_RANGE; dx <= LAVA_PROXIMITY_RANGE; dx++) {
            for (int dy = -2; dy <= 2; dy++) {
                for (int dz = -LAVA_PROXIMITY_RANGE; dz <= LAVA_PROXIMITY_RANGE; dz++) {
                    if (world.getBlockState(center.add(dx, dy, dz)).isOf(Blocks.LAVA)) {
                        count++;
                    }
                }
            }
        }
        return count;
    }

    private int countNearbyFire(World world, BlockPos center) {
        int count = 0;
        for (int dx = -LAVA_PROXIMITY_RANGE; dx <= LAVA_PROXIMITY_RANGE; dx++) {
            for (int dy = -1; dy <= 2; dy++) {
                for (int dz = -LAVA_PROXIMITY_RANGE; dz <= LAVA_PROXIMITY_RANGE; dz++) {
                    if (world.getBlockState(center.add(dx, dy, dz)).isOf(Blocks.FIRE)) {
                        count++;
                    }
                }
            }
        }
        return count;
    }
}
