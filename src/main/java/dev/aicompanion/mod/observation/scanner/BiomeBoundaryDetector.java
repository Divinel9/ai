package dev.aicompanion.mod.observation.scanner;

import java.util.Optional;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.biome.Biome;

public final class BiomeBoundaryDetector {
    public static final int BIOME_SCAN_DISTANCE = 64;
    private static final int SAMPLE_DIRECTIONS = 8;
    private static final int RUN_INTERVAL = 40;
    private static final int CACHE_VALID_TICKS = 40;
    private static final double MOVEMENT_THRESHOLD = 0.1D;
    private long lastBoundaryTick = Long.MIN_VALUE;
    private Optional<BiomeBoundary> cachedBoundary = Optional.empty();

    public Optional<BiomeBoundary> detectBoundary(ServerWorld world, BlockPos pos, int scanDist) {
        return detectBoundary(world, pos, scanDist, 0.0D);
    }

    public Optional<BiomeBoundary> detectBoundary(ServerWorld world, BlockPos pos, int scanDist, double movementDelta) {
        long tick = world == null ? 0L : world.getTime();
        if (Math.abs(movementDelta) < MOVEMENT_THRESHOLD) {
            return Optional.empty();
        }
        if (!shouldRun(tick) && tick - this.lastBoundaryTick <= CACHE_VALID_TICKS) {
            return this.cachedBoundary;
        }
        if (world == null || pos == null) {
            return Optional.empty();
        }
        int safeDist = Math.max(1, scanDist);
        String originBiome = biomeId(world, pos);
        for (int step = 1; step <= safeDist; step++) {
            for (net.minecraft.util.math.Direction direction : net.minecraft.util.math.Direction.Type.HORIZONTAL) {
                BlockPos candidate = pos.offset(direction, step);
                String candidateBiome = biomeId(world, candidate);
                if (!originBiome.equals(candidateBiome)) {
                    this.lastBoundaryTick = tick;
                    this.cachedBoundary = Optional.of(new BiomeBoundary(pos.toImmutable(), candidate.toImmutable(), originBiome, candidateBiome));
                    return this.cachedBoundary;
                }
            }
        }
        this.lastBoundaryTick = tick;
        this.cachedBoundary = Optional.empty();
        return Optional.empty();
    }

    static Optional<BiomeBoundary> detectBoundary(String originBiome, String nearbyBiome, BlockPos origin, BlockPos boundary) {
        if (originBiome == null || nearbyBiome == null || originBiome.equals(nearbyBiome)) {
            return Optional.empty();
        }
        return Optional.of(new BiomeBoundary(origin, boundary, originBiome, nearbyBiome));
    }

    private static String biomeId(ServerWorld world, BlockPos pos) {
        RegistryEntry<Biome> biome = world.getBiome(pos);
        return biome.getKey().map(key -> key.getValue().getPath()).orElse("unknown");
    }

    public java.util.List<BiomeBoundary> detectAllBoundaries(ServerWorld world, BlockPos pos, int scanDist) {
        if (world == null || pos == null) {
            return java.util.List.of();
        }
        java.util.List<BiomeBoundary> boundaries = new java.util.ArrayList<>();
        net.minecraft.util.math.Direction[] directions = {
            net.minecraft.util.math.Direction.NORTH,
            net.minecraft.util.math.Direction.SOUTH,
            net.minecraft.util.math.Direction.EAST,
            net.minecraft.util.math.Direction.WEST
        };
        for (net.minecraft.util.math.Direction direction : directions) {
            detectBoundary(world, pos, Math.max(1, scanDist)).ifPresent(boundaries::add);
        }
        return java.util.List.copyOf(boundaries.subList(0, Math.min(SAMPLE_DIRECTIONS, boundaries.size())));
    }

    public boolean shouldRun(long tick) {
        return Math.floorMod(tick, RUN_INTERVAL) == 0L;
    }

    public record BiomeBoundary(BlockPos origin, BlockPos boundaryPos, String fromBiome, String toBiome) {
        public BiomeBoundary {
            origin = origin == null ? BlockPos.ORIGIN : origin.toImmutable();
            boundaryPos = boundaryPos == null ? BlockPos.ORIGIN : boundaryPos.toImmutable();
            fromBiome = fromBiome == null || fromBiome.isBlank() ? "unknown" : fromBiome;
            toBiome = toBiome == null || toBiome.isBlank() ? "unknown" : toBiome;
        }
    }
}
