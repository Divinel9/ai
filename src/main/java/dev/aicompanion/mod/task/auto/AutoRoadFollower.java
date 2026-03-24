package dev.aicompanion.mod.task.auto;

import java.util.ArrayList;
import java.util.ArrayDeque;
import java.util.Comparator;
import java.util.Deque;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.minecraft.registry.Registries;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

public final class AutoRoadFollower {
    public static final int ROAD_SEARCH_RADIUS = 8;
    private static final int PATH_HISTORY_SIZE = 20;
    private static final int LOOP_DETECT_SAME_POS_THRESHOLD = 2;
    private static final boolean REROUTE_ON_LOOP = true;
    private static final Set<String> ROAD_BLOCK_IDS = Set.of("dirt_path", "gravel", "cobblestone", "stone_bricks");
    private final Deque<BlockPos> pathHistory = new ArrayDeque<>();

    public Optional<List<BlockPos>> findRoad(ServerWorld world, BlockPos pos, int searchRadius) {
        if (world == null || pos == null) {
            return Optional.empty();
        }
        int safeRadius = Math.max(1, searchRadius);
        List<BlockPos> road = new ArrayList<>();
        for (int x = -safeRadius; x <= safeRadius; x++) {
            for (int z = -safeRadius; z <= safeRadius; z++) {
                BlockPos candidate = pos.add(x, 0, z);
                String blockId = Registries.BLOCK.getId(world.getBlockState(candidate).getBlock()).getPath();
                if (ROAD_BLOCK_IDS.contains(blockId)) {
                    road.add(candidate.toImmutable());
                }
            }
        }
        if (road.isEmpty()) {
            return Optional.empty();
        }
        Comparator<BlockPos> comparator = Comparator.comparingDouble(candidate -> candidate.getSquaredDistance(pos));
        if (shouldReroute()) {
            comparator = comparator.reversed();
        }
        List<BlockPos> ordered = road.stream().distinct().sorted(comparator).toList();
        return Optional.of(List.copyOf(ordered));
    }

    public void recordStep(BlockPos pos) {
        if (pos == null) {
            return;
        }
        this.pathHistory.addLast(pos.toImmutable());
        while (this.pathHistory.size() > PATH_HISTORY_SIZE) {
            this.pathHistory.removeFirst();
        }
    }

    public boolean shouldReroute() {
        return REROUTE_ON_LOOP && isOscillating();
    }

    public Optional<BlockPos> rerouteTarget(List<BlockPos> road, BlockPos currentPos) {
        if (road == null || road.isEmpty() || currentPos == null) {
            return Optional.empty();
        }
        Comparator<BlockPos> comparator = Comparator.comparingDouble(candidate -> candidate.getSquaredDistance(currentPos));
        if (shouldReroute()) {
            comparator = comparator.reversed();
        }
        return road.stream()
            .filter(candidate -> candidate != null)
            .map(BlockPos::toImmutable)
            .distinct()
            .sorted(comparator)
            .findFirst();
    }

    private boolean isOscillating() {
        if (this.pathHistory.size() < 4) {
            return false;
        }
        List<BlockPos> snapshot = List.copyOf(this.pathHistory);
        int size = snapshot.size();
        BlockPos first = snapshot.get(size - 4);
        BlockPos second = snapshot.get(size - 3);
        BlockPos third = snapshot.get(size - 2);
        BlockPos fourth = snapshot.get(size - 1);
        return !first.equals(second)
            && first.equals(third)
            && second.equals(fourth)
            && countRecent(first) >= LOOP_DETECT_SAME_POS_THRESHOLD;
    }

    private int countRecent(BlockPos target) {
        int count = 0;
        for (BlockPos pos : this.pathHistory) {
            if (target.equals(pos)) {
                count++;
            }
        }
        return count;
    }
}
