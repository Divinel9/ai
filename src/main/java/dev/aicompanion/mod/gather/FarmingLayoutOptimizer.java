package dev.aicompanion.mod.gather;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.math.BlockPos;

final class FarmingLayoutOptimizer {
    static final int LAYOUT_UNIT_SIZE = 9;
    record FieldLayout(int width, int depth, List<BlockPos> waterSpots) {}

    FieldLayout calculateOptimalLayout(int width, int depth) {
        int normalizedWidth = Math.max(1, width);
        int normalizedDepth = Math.max(1, depth);
        List<BlockPos> waterSpots = new ArrayList<>();
        for (int x = LAYOUT_UNIT_SIZE / 2; x < normalizedWidth; x += LAYOUT_UNIT_SIZE) {
            for (int z = LAYOUT_UNIT_SIZE / 2; z < normalizedDepth; z += LAYOUT_UNIT_SIZE) {
                waterSpots.add(new BlockPos(x, 0, z));
            }
        }
        if (waterSpots.isEmpty()) {
            waterSpots.add(new BlockPos(normalizedWidth / 2, 0, normalizedDepth / 2));
        }
        return new FieldLayout(normalizedWidth, normalizedDepth, List.copyOf(waterSpots));
    }

    FieldLayout generateOptimalLayout(int width, int height) {
        return calculateOptimalLayout(width, height);
    }

    String emitCode(FieldLayout layout) {
        FieldLayout normalized = layout == null ? new FieldLayout(1, 1, List.of(BlockPos.ORIGIN)) : layout;
        return "farm:layout:width=" + normalized.width()
            + ":depth=" + normalized.depth()
            + ":water_spots=" + normalized.waterSpots().size();
    }
}
