package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.block.Blocks;
import net.minecraft.entity.mob.CreeperEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.world.World;

public final class SurvivalNavigationSafety {
    private static final double CREEPER_BLAST_RADIUS = 7.0D;
    private static final int HAZARD_SCAN_RADIUS = 4;
    private static final int PATH_CHECK_DISTANCE = 6;
    private static final int MAX_DANGER_ZONES = 50;
    private static final int TICK_INTERVAL = 10;
    private final List<BlockPos> dangerZones = new ArrayList<>();
    private int tickCounter;

    public String tick(CompanionEntity companion) {
        try {
            this.tickCounter++;
            if (this.tickCounter % TICK_INTERVAL != 0) {
                return "nav_safety:skip";
            }

            World world = companion.getWorld();
            BlockPos pos = companion.getBlockPos();

            List<CreeperEntity> creepers = companion.getWorld().getEntitiesByClass(
                CreeperEntity.class,
                companion.getBoundingBox().expand(CREEPER_BLAST_RADIUS * 2),
                CreeperEntity::isAlive);
            for (CreeperEntity creeper : creepers) {
                double dist = companion.distanceTo(creeper);
                if (dist < CREEPER_BLAST_RADIUS) {
                    return "nav_safety:creeper_danger:dist=" + (int) dist;
                }
            }

            if (world.isNight()) {
                int lightLevel = world.getLightLevel(pos);
                if (lightLevel < 7) {
                    return "nav_safety:dark_path:light=" + lightLevel;
                }
            }

            String hazard = checkPathHazards(world, pos, companion);
            if (hazard != null) {
                return hazard;
            }

            if (isInDangerZone(pos)) {
                return "nav_safety:in_danger_zone:reroute";
            }

            return "nav_safety:safe";
        } catch (Exception e) {
            return "nav_safety:error";
        }
    }

    private String checkPathHazards(World world, BlockPos pos, CompanionEntity companion) {
        net.minecraft.util.math.Vec3d facing = companion.getRotationVector();
        for (int step = 1; step <= PATH_CHECK_DISTANCE; step++) {
            BlockPos check = pos.add(
                (int) (facing.x * step),
                0,
                (int) (facing.z * step));
            if (world.getBlockState(check).isOf(Blocks.LAVA)) {
                return "nav_safety:hazard:lava_ahead:step=" + step;
            }
            if (world.getBlockState(check.down()).isAir()
                && world.getBlockState(check.down(2)).isAir()
                && world.getBlockState(check.down(3)).isAir()) {
                return "nav_safety:hazard:cliff_ahead:step=" + step;
            }
            if (world.getBlockState(check).isOf(Blocks.FIRE)
                || world.getBlockState(check).isOf(Blocks.SOUL_FIRE)) {
                return "nav_safety:hazard:fire_ahead:step=" + step;
            }
        }
        return null;
    }

    public void markDangerZone(BlockPos pos) {
        if (this.dangerZones.size() >= MAX_DANGER_ZONES) {
            this.dangerZones.remove(0);
        }
        this.dangerZones.add(pos);
    }

    private boolean isInDangerZone(BlockPos pos) {
        for (BlockPos danger : this.dangerZones) {
            if (pos.getSquaredDistance(danger) < 25.0D) {
                return true;
            }
        }
        return false;
    }

    public List<BlockPos> getDangerZones() {
        return List.copyOf(this.dangerZones);
    }
}
