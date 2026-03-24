package dev.aicompanion.mod.gather;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

final class AnimalTransportPathfinder {
    static final int TRANSPORT_MAX_DISTANCE = 64;
    static final int WAYPOINT_STEP = 12;

    List<BlockPos> findTransportPath(BlockPos from, BlockPos to, ServerWorld world) {
        if (world == null) {
            return findTransportPath(from, to);
        }
        return findTransportPath(from, to);
    }

    List<BlockPos> findTransportPath(BlockPos from, BlockPos to) {
        if (from == null || to == null) {
            return List.of();
        }
        double distance = Math.sqrt(from.getSquaredDistance(to));
        if (distance > TRANSPORT_MAX_DISTANCE) {
            int steps = Math.max(1, TRANSPORT_MAX_DISTANCE / WAYPOINT_STEP);
            List<BlockPos> partial = new ArrayList<>();
            partial.add(from.toImmutable());
            for (int i = 1; i <= steps; i++) {
                double ratio = (double) i / (double) steps;
                partial.add(interpolate(from, to, ratio));
            }
            return List.copyOf(partial);
        }
        List<BlockPos> path = new ArrayList<>();
        path.add(from.toImmutable());
        path.add(interpolate(from, to, 0.5D));
        path.add(to.toImmutable());
        return List.copyOf(path);
    }

    private BlockPos interpolate(BlockPos from, BlockPos to, double ratio) {
        double clamped = Math.max(0.0D, Math.min(1.0D, ratio));
        int x = (int) Math.round(from.getX() + (to.getX() - from.getX()) * clamped);
        int y = (int) Math.round(from.getY() + (to.getY() - from.getY()) * clamped);
        int z = (int) Math.round(from.getZ() + (to.getZ() - from.getZ()) * clamped);
        return new BlockPos(x, y, z);
    }

    String emitCode(int length) {
        return "animal:transport_path:length=" + Math.max(0, length);
    }
}
