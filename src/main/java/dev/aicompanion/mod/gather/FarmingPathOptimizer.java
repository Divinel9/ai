package dev.aicompanion.mod.gather;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.util.math.BlockPos;

final class FarmingPathOptimizer {
    static final boolean ROW_DIRECTION_ALTERNATE = true;
    static final int PATH_RECALC_INTERVAL = 50;
    static final boolean SKIP_EMPTY_ROWS = true;

    List<BlockPos> optimizePath(FarmingTaskController.FieldBounds field, BlockPos start) {
        if (field == null || field.area() <= 0) {
            return List.of();
        }
        List<BlockPos> path = new ArrayList<>();
        for (int z = field.min().getZ(); z <= field.max().getZ(); z++) {
            boolean forward = !ROW_DIRECTION_ALTERNATE || (z - field.min().getZ()) % 2 == 0;
            if (forward) {
                for (int x = field.min().getX(); x <= field.max().getX(); x++) {
                    path.add(new BlockPos(x, field.min().getY(), z));
                }
            } else {
                for (int x = field.max().getX(); x >= field.min().getX(); x--) {
                    path.add(new BlockPos(x, field.min().getY(), z));
                }
            }
        }
        if (start == null || path.isEmpty()) {
            return path;
        }
        int startIndex = path.stream()
            .min(Comparator.comparingDouble(pos -> pos.getSquaredDistance(start)))
            .map(path::indexOf)
            .orElse(0);
        List<BlockPos> rotated = new ArrayList<>(path.size());
        for (int i = 0; i < path.size(); i++) {
            rotated.add(path.get((startIndex + i) % path.size()));
        }
        return rotated;
    }

    List<BlockPos> optimizeFarmPath(List<BlockPos> harvestPoints, BlockPos start) {
        if (harvestPoints == null || harvestPoints.isEmpty()) {
            return List.of();
        }
        List<BlockPos> remaining = new ArrayList<>(harvestPoints);
        List<BlockPos> ordered = new ArrayList<>(remaining.size());
        BlockPos cursor = start == null ? remaining.get(0) : start;
        while (!remaining.isEmpty()) {
            BlockPos currentCursor = cursor;
            BlockPos next = remaining.stream()
                .min(Comparator.comparingDouble(pos -> pos.getSquaredDistance(currentCursor)))
                .orElse(remaining.get(0));
            ordered.add(next);
            remaining.remove(next);
            cursor = next;
        }
        return List.copyOf(ordered);
    }
}
