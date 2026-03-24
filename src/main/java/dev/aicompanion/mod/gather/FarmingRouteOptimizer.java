package dev.aicompanion.mod.gather;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.util.math.BlockPos;

final class FarmingRouteOptimizer {
    static final int ROUTE_MAX_FIELDS = 20;

    List<BlockPos> optimizeRoute(List<BlockPos> fields, BlockPos home) {
        if (fields == null || fields.isEmpty()) {
            return List.of();
        }
        List<BlockPos> remaining = new ArrayList<>(fields.stream().limit(ROUTE_MAX_FIELDS).toList());
        List<BlockPos> ordered = new ArrayList<>(remaining.size());
        BlockPos cursor = home == null ? remaining.get(0) : home;
        while (!remaining.isEmpty()) {
            BlockPos current = cursor;
            BlockPos next = remaining.stream()
                .min(Comparator.comparingDouble(pos -> pos.getSquaredDistance(current)))
                .orElse(remaining.get(0));
            ordered.add(next);
            remaining.remove(next);
            cursor = next;
        }
        return List.copyOf(ordered);
    }
}
