package dev.aicompanion.mod.task.auto;

import dev.aicompanion.mod.observation.hazard.SafeZoneIdentifier;
import java.util.Optional;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

public final class AutoShelterSeeker {
    public static final int SHELTER_SEARCH_RADIUS = 24;
    private final SafeZoneIdentifier safeZoneIdentifier = new SafeZoneIdentifier();

    public Optional<BlockPos> findShelter(ServerWorld world, BlockPos pos, int radius) {
        if (world == null || pos == null) {
            return Optional.empty();
        }
        SafeZoneIdentifier.SafeZone best = this.safeZoneIdentifier.getBestZone(
            this.safeZoneIdentifier.identifySafeZones(world, pos, Math.max(1, radius)));
        if (best != null) {
            return Optional.of(best.pos());
        }
        int safeRadius = Math.max(1, radius);
        BlockPos bestPos = null;
        double bestScore = Double.NEGATIVE_INFINITY;
        for (int x = -safeRadius; x <= safeRadius; x++) {
            for (int y = -4; y <= 4; y++) {
                for (int z = -safeRadius; z <= safeRadius; z++) {
                    BlockPos candidate = pos.add(x, y, z);
                    if (!world.getBlockState(candidate).isAir() || !world.getBlockState(candidate.up()).isAir()) {
                        continue;
                    }
                    if (!world.getBlockState(candidate.down()).blocksMovement()) {
                        continue;
                    }
                    double score = shelterScore(world, pos, candidate);
                    if (score > bestScore) {
                        bestScore = score;
                        bestPos = candidate.toImmutable();
                    }
                }
            }
        }
        return Optional.ofNullable(bestPos);
    }

    private double shelterScore(ServerWorld world, BlockPos origin, BlockPos candidate) {
        double score = 0.0D;
        if (!world.isSkyVisible(candidate)) {
            score += 4.0D;
        }
        if (world.getBlockState(candidate.north()).blocksMovement()) {
            score += 1.0D;
        }
        if (world.getBlockState(candidate.south()).blocksMovement()) {
            score += 1.0D;
        }
        if (world.getBlockState(candidate.east()).blocksMovement()) {
            score += 1.0D;
        }
        if (world.getBlockState(candidate.west()).blocksMovement()) {
            score += 1.0D;
        }
        score += Math.max(0.0D, 2.0D - (posDistance(origin, candidate) / Math.max(1.0D, SHELTER_SEARCH_RADIUS)));
        return score;
    }

    private static double posDistance(BlockPos left, BlockPos right) {
        return left == null || right == null ? Double.POSITIVE_INFINITY : Math.sqrt(left.getSquaredDistance(right));
    }
}
