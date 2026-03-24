package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.block.Blocks;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public final class SurvivalOxygenController {
    private static final int LOW_AIR_THRESHOLD = 60;
    private static final int CRITICAL_AIR_THRESHOLD = 20;
    private static final int TICK_INTERVAL = 5;
    private static final int AIR_POCKET_SCAN_RADIUS = 8;
    private int tickCounter;

    public String tick(CompanionEntity companion) {
        try {
            this.tickCounter++;
            if (this.tickCounter % TICK_INTERVAL != 0) {
                return "oxygen:skip";
            }

            if (!companion.isSubmergedInWater()) {
                return "oxygen:not_underwater";
            }

            if (companion.hasStatusEffect(StatusEffects.WATER_BREATHING)) {
                return "oxygen:water_breathing_active";
            }

            int air = companion.getAir();
            int maxAir = companion.getMaxAir();

            if (air <= CRITICAL_AIR_THRESHOLD) {
                BlockPos airPocket = findAirPocket(companion.getWorld(), companion.getBlockPos());
                if (airPocket != null) {
                    companion.getNavigation().startMovingTo(
                        airPocket.getX(), airPocket.getY(), airPocket.getZ(), 1.5D);
                    return "oxygen:critical:moving_to_air_pocket";
                }
                return "oxygen:critical:surface_now";
            }

            if (air <= LOW_AIR_THRESHOLD) {
                BlockPos surface = findSurface(companion.getWorld(), companion.getBlockPos());
                if (surface != null) {
                    companion.getNavigation().startMovingTo(
                        surface.getX(), surface.getY(), surface.getZ(), 1.3D);
                    return "oxygen:low:surfacing";
                }
                return "oxygen:low:suggest_potion";
            }

            return "oxygen:ok:" + air + "/" + maxAir;
        } catch (Exception e) {
            return "oxygen:error";
        }
    }

    private BlockPos findAirPocket(World world, BlockPos center) {
        for (int dx = -AIR_POCKET_SCAN_RADIUS; dx <= AIR_POCKET_SCAN_RADIUS; dx++) {
            for (int dy = -2; dy <= AIR_POCKET_SCAN_RADIUS; dy++) {
                for (int dz = -AIR_POCKET_SCAN_RADIUS; dz <= AIR_POCKET_SCAN_RADIUS; dz++) {
                    BlockPos check = center.add(dx, dy, dz);
                    if (world.getBlockState(check).isAir()
                        && world.getBlockState(check.down()).isOf(Blocks.WATER)) {
                        return check;
                    }
                }
            }
        }
        return null;
    }

    private BlockPos findSurface(World world, BlockPos center) {
        BlockPos check = center;
        for (int i = 0; i < 32; i++) {
            check = check.up();
            if (world.getBlockState(check).isAir()) {
                return check;
            }
        }
        return null;
    }
}
