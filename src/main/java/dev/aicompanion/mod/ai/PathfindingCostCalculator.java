package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.block.Blocks;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.world.LightType;
import net.minecraft.world.World;

/**
 * Path cost calculation considering distance, danger, and time-of-day.
 */
public final class PathfindingCostCalculator {
    private static final double BASE_DISTANCE_COST = 1.0D;
    private static final double LAVA_COST = 50.0D;
    private static final double CLIFF_COST = 30.0D;
    private static final double HOSTILE_COST = 20.0D;
    private static final double DARK_NIGHT_COST = 10.0D;
    private static final double WATER_COST = 3.0D;
    private static final int DARK_THRESHOLD = 7;
    private static final int CLIFF_DROP = 4;
    private static final double HOSTILE_SCAN_RADIUS = 8.0D;

    public double calculateCost(World world, BlockPos from, BlockPos to, boolean isNight) {
        try {
            if (world == null || from == null || to == null) return Double.MAX_VALUE;
            double cost = distanceCost(from, to);
            cost += dangerCost(world, to);
            if (isNight) {
                cost += timeOfDayCost(world, to);
            }
            return cost;
        } catch (Exception e) {
            return Double.MAX_VALUE;
        }
    }

    public double distanceCost(BlockPos from, BlockPos to) {
        try {
            if (from == null || to == null) return Double.MAX_VALUE;
            double dx = to.getX() - from.getX();
            double dy = to.getY() - from.getY();
            double dz = to.getZ() - from.getZ();
            return Math.sqrt(dx * dx + dy * dy + dz * dz) * BASE_DISTANCE_COST;
        } catch (Exception e) {
            return Double.MAX_VALUE;
        }
    }

    public double dangerCost(World world, BlockPos pos) {
        try {
            if (world == null || pos == null) return 0.0D;
            double cost = 0.0D;

            if (hasNearbyLava(world, pos)) cost += LAVA_COST;
            if (isCliffEdge(world, pos)) cost += CLIFF_COST;
            if (world.getBlockState(pos).isOf(Blocks.WATER)) cost += WATER_COST;

            long hostiles = world.getEntitiesByClass(HostileEntity.class,
                new Box(pos).expand(HOSTILE_SCAN_RADIUS), e -> true).size();
            cost += hostiles * HOSTILE_COST;

            return cost;
        } catch (Exception e) {
            return 0.0D;
        }
    }

    public double timeOfDayCost(World world, BlockPos pos) {
        try {
            if (world == null || pos == null) return 0.0D;
            int blockLight = world.getLightLevel(LightType.BLOCK, pos);
            if (blockLight < DARK_THRESHOLD) {
                return DARK_NIGHT_COST * (1.0D - (double) blockLight / DARK_THRESHOLD);
            }
            return 0.0D;
        } catch (Exception e) {
            return 0.0D;
        }
    }

    public BlockPos cheapestPath(World world, BlockPos from, List<BlockPos> candidates, boolean isNight) {
        try {
            if (candidates == null || candidates.isEmpty()) return null;
            return candidates.stream()
                .min(Comparator.comparingDouble(pos -> calculateCost(world, from, pos, isNight)))
                .orElse(null);
        } catch (Exception e) {
            return null;
        }
    }

    private boolean hasNearbyLava(World world, BlockPos pos) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (world.getBlockState(pos.add(dx, 0, dz)).isOf(Blocks.LAVA)
                    || world.getBlockState(pos.add(dx, -1, dz)).isOf(Blocks.LAVA)) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean isCliffEdge(World world, BlockPos pos) {
        if (!world.getBlockState(pos.down()).isAir()) return false;
        int drop = 0;
        BlockPos check = pos.down();
        while (drop < CLIFF_DROP + 1 && world.getBlockState(check).isAir()) {
            drop++;
            check = check.down();
        }
        return drop >= CLIFF_DROP;
    }
}
