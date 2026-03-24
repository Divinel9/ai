package dev.aicompanion.mod.task.auto;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Optional;
import net.minecraft.block.BedBlock;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

public final class AutoBedSeeker {
    public static final int BED_SEARCH_RADIUS = 32;
    private static final long SPAWN_POINT_CHECK_INTERVAL = 1200L;
    private static final int MAX_SPAWN_POINTS = 5;
    private static final double SPAWN_POINT_VALIDITY_RADIUS = 5.0D;
    private final Deque<BlockPos> spawnPoints = new ArrayDeque<>();

    public Optional<BlockPos> findNearestBed(ServerWorld world, BlockPos pos, int radius) {
        if (world == null || pos == null) {
            return Optional.empty();
        }
        int safeRadius = Math.max(1, radius);
        BlockPos bestPos = null;
        double bestDistance = Double.MAX_VALUE;
        for (int x = -safeRadius; x <= safeRadius; x++) {
            for (int y = -4; y <= 4; y++) {
                for (int z = -safeRadius; z <= safeRadius; z++) {
                    BlockPos candidate = pos.add(x, y, z);
                    if (!(world.getBlockState(candidate).getBlock() instanceof BedBlock)) {
                        continue;
                    }
                    double distance = pos.getSquaredDistance(candidate);
                    if (distance < bestDistance) {
                        bestDistance = distance;
                        bestPos = candidate.toImmutable();
                    }
                }
            }
        }
        rememberSpawnPoint(bestPos);
        return Optional.ofNullable(bestPos);
    }

    public void rememberSpawnPoint(BlockPos pos) {
        if (pos == null) {
            return;
        }
        this.spawnPoints.removeIf(existing -> existing.equals(pos));
        this.spawnPoints.addFirst(pos.toImmutable());
        while (this.spawnPoints.size() > MAX_SPAWN_POINTS) {
            this.spawnPoints.removeLast();
        }
    }

    public List<BlockPos> spawnPoints() {
        return List.copyOf(this.spawnPoints);
    }

    public boolean shouldRefreshSpawnPoints(long tick) {
        return tick >= 0L && tick % SPAWN_POINT_CHECK_INTERVAL == 0L;
    }

    public Optional<BlockPos> preferredReturnPoint(BlockPos currentPos) {
        if (currentPos == null) {
            return this.spawnPoints.stream().findFirst();
        }
        return this.spawnPoints.stream()
            .filter(point -> point.getSquaredDistance(currentPos) <= SPAWN_POINT_VALIDITY_RADIUS * SPAWN_POINT_VALIDITY_RADIUS)
            .findFirst()
            .or(() -> this.spawnPoints.stream().findFirst());
    }
}
