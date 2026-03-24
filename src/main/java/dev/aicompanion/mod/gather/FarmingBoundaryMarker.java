package dev.aicompanion.mod.gather;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.util.math.BlockPos;

final class FarmingBoundaryMarker {
    static final String BOUNDARY_BLOCK_TYPE = "oak_fence";

    List<BlockPos> markBoundary(BlockPos min, BlockPos max) {
        if (min == null || max == null) {
            return List.of();
        }
        Set<BlockPos> boundary = new LinkedHashSet<>();
        for (int x = min.getX(); x <= max.getX(); x++) {
            boundary.add(new BlockPos(x, min.getY(), min.getZ()));
            boundary.add(new BlockPos(x, min.getY(), max.getZ()));
        }
        for (int z = min.getZ(); z <= max.getZ(); z++) {
            boundary.add(new BlockPos(min.getX(), min.getY(), z));
            boundary.add(new BlockPos(max.getX(), min.getY(), z));
        }
        return List.copyOf(new ArrayList<>(boundary));
    }

    String emitCode(int boundaryCount) {
        return "farm:boundary:block=" + BOUNDARY_BLOCK_TYPE + ":count=" + Math.max(0, boundaryCount);
    }
}
