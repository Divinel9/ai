package dev.aicompanion.mod.gather;

import java.util.Comparator;
import java.util.List;
import net.minecraft.util.math.BlockPos;

final class AnimalEggCollectionRoute {
    static final long EGG_LAY_INTERVAL_TICKS = 6000L;

    List<BlockPos> planEggRoute(List<BlockPos> chickenPens, BlockPos start) {
        if (chickenPens == null || chickenPens.isEmpty()) {
            return List.of();
        }
        BlockPos origin = start == null ? BlockPos.ORIGIN : start;
        return chickenPens.stream()
            .filter(java.util.Objects::nonNull)
            .map(BlockPos::toImmutable)
            .sorted(Comparator.comparingDouble(pos -> pos.getSquaredDistance(origin)))
            .toList();
    }

    String emitCode(int routeLength) {
        return "animal:egg_route:length=" + Math.max(0, routeLength);
    }
}
