package dev.aicompanion.mod.gather;

import java.util.List;
import net.minecraft.util.math.BlockPos;

final class FarmingFieldLayout {
    record LayoutPlan(int width, int depth, int walkwayColumns, int waterSources, List<BlockPos> anchors) {}

    private final FarmingLayoutOptimizer farmingLayoutOptimizer = new FarmingLayoutOptimizer();

    LayoutPlan plan(int farmlandCount) {
        int width = localWidth(Math.max(1, farmlandCount));
        int depth = Math.max(1, (int) Math.ceil(Math.max(1, farmlandCount) / (double) Math.max(1, width)));
        FarmingLayoutOptimizer.FieldLayout layout = this.farmingLayoutOptimizer.calculateOptimalLayout(width, depth);
        int walkwayColumns = Math.max(1, width / 4);
        return new LayoutPlan(width, depth, walkwayColumns, layout.waterSpots().size(), layout.waterSpots());
    }

    String emitCode(LayoutPlan plan) {
        LayoutPlan resolved = plan == null ? new LayoutPlan(1, 1, 1, 1, List.of(BlockPos.ORIGIN)) : plan;
        return "farm:field_layout:width=" + resolved.width()
            + ":depth=" + resolved.depth()
            + ":walkways=" + resolved.walkwayColumns()
            + ":water=" + resolved.waterSources();
    }

    private int localWidth(int farmlandCount) {
        int width = (int) Math.ceil(Math.sqrt(Math.max(1, farmlandCount)));
        return width % 2 == 0 ? width + 1 : width;
    }
}
