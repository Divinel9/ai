package dev.aicompanion.mod.gather;

import java.util.LinkedHashSet;
import java.util.Set;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

final class FarmingCollectionPoint {
    static final int COLLECTION_SEARCH_RADIUS = 10;

    BlockPos designateCollectionPoint(BlockPos fieldCenter, ServerWorld world) {
        if (fieldCenter == null || world == null) {
            return BlockPos.ORIGIN;
        }
        for (BlockPos pos : candidatePoints(fieldCenter)) {
            if (world.getBlockState(pos).isAir() && world.getBlockState(pos.down()).isOpaque()) {
                return pos.toImmutable();
            }
        }
        return fieldCenter.toImmutable();
    }

    Set<BlockPos> candidatePoints(BlockPos fieldCenter) {
        if (fieldCenter == null) {
            return Set.of();
        }
        Set<BlockPos> points = new LinkedHashSet<>();
        points.add(fieldCenter.north(2));
        points.add(fieldCenter.east(2));
        points.add(fieldCenter.south(2));
        points.add(fieldCenter.west(2));
        points.add(fieldCenter.up());
        return Set.copyOf(points);
    }

    String emitCode(BlockPos pos) {
        BlockPos target = pos == null ? BlockPos.ORIGIN : pos;
        return "farm:collection_point:pos=" + target.getX() + "," + target.getY() + "," + target.getZ();
    }
}
