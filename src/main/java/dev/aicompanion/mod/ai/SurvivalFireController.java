package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.block.Blocks;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public final class SurvivalFireController {
    private static final int FIRE_SCAN_RADIUS = 4;
    private static final int WATER_SCAN_RADIUS = 12;
    private static final int TICK_INTERVAL = 5;
    private int tickCounter;

    public String tick(CompanionEntity companion) {
        try {
            this.tickCounter++;
            if (this.tickCounter % TICK_INTERVAL != 0) {
                return "fire:skip";
            }

            if (companion.isOnFire()) {
                if (companion.hasStatusEffect(StatusEffects.FIRE_RESISTANCE)) {
                    return "fire:on_fire:resistant";
                }
                BlockPos water = findNearbyWater(companion.getWorld(), companion.getBlockPos());
                if (water != null) {
                    companion.getNavigation().startMovingTo(
                        water.getX(), water.getY(), water.getZ(), 1.6D);
                    return "fire:on_fire:moving_to_water";
                }
                return "fire:on_fire:suggest_potion";
            }

            World world = companion.getWorld();
            BlockPos pos = companion.getBlockPos();
            int fireBlocks = countNearbyFire(world, pos);
            if (fireBlocks > 0) {
                return "fire:nearby_fire:" + fireBlocks + ":avoid";
            }

            int lavaBlocks = countNearbyLava(world, pos);
            if (lavaBlocks > 0) {
                return "fire:nearby_lava:" + lavaBlocks + ":warning";
            }

            return "fire:safe";
        } catch (Exception e) {
            return "fire:error";
        }
    }

    private BlockPos findNearbyWater(World world, BlockPos center) {
        BlockPos nearest = null;
        double nearestDist = Double.MAX_VALUE;
        for (int dx = -WATER_SCAN_RADIUS; dx <= WATER_SCAN_RADIUS; dx++) {
            for (int dy = -3; dy <= 3; dy++) {
                for (int dz = -WATER_SCAN_RADIUS; dz <= WATER_SCAN_RADIUS; dz++) {
                    BlockPos check = center.add(dx, dy, dz);
                    if (world.getBlockState(check).isOf(Blocks.WATER)) {
                        double dist = center.getSquaredDistance(check);
                        if (dist < nearestDist) {
                            nearestDist = dist;
                            nearest = check;
                        }
                    }
                }
            }
        }
        return nearest;
    }

    private int countNearbyFire(World world, BlockPos center) {
        int count = 0;
        for (int dx = -FIRE_SCAN_RADIUS; dx <= FIRE_SCAN_RADIUS; dx++) {
            for (int dy = -1; dy <= 2; dy++) {
                for (int dz = -FIRE_SCAN_RADIUS; dz <= FIRE_SCAN_RADIUS; dz++) {
                    if (world.getBlockState(center.add(dx, dy, dz)).isOf(Blocks.FIRE)
                        || world.getBlockState(center.add(dx, dy, dz)).isOf(Blocks.SOUL_FIRE)) {
                        count++;
                    }
                }
            }
        }
        return count;
    }

    private int countNearbyLava(World world, BlockPos center) {
        int count = 0;
        for (int dx = -FIRE_SCAN_RADIUS; dx <= FIRE_SCAN_RADIUS; dx++) {
            for (int dy = -2; dy <= 1; dy++) {
                for (int dz = -FIRE_SCAN_RADIUS; dz <= FIRE_SCAN_RADIUS; dz++) {
                    if (world.getBlockState(center.add(dx, dy, dz)).isOf(Blocks.LAVA)) {
                        count++;
                    }
                }
            }
        }
        return count;
    }
}
