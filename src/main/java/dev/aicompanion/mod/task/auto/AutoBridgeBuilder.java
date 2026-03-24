package dev.aicompanion.mod.task.auto;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

public final class AutoBridgeBuilder {
    public static final int BRIDGE_MAX_LENGTH = 10;

    public Optional<BridgePlan> planBridge(ServerWorld world, BlockPos gapStart, BlockPos gapEnd) {
        if (gapStart == null || gapEnd == null) {
            return Optional.empty();
        }
        int length = Math.abs(gapEnd.getX() - gapStart.getX()) + Math.abs(gapEnd.getZ() - gapStart.getZ());
        if (length <= 0 || length > BRIDGE_MAX_LENGTH) {
            return Optional.empty();
        }
        List<BlockPos> placements = new ArrayList<>();
        int stepX = Integer.compare(gapEnd.getX(), gapStart.getX());
        int stepZ = Integer.compare(gapEnd.getZ(), gapStart.getZ());
        BlockPos cursor = gapStart;
        while (!cursor.equals(gapEnd)) {
            placements.add(cursor.toImmutable());
            cursor = cursor.add(stepX, 0, stepZ);
        }
        placements.add(gapEnd.toImmutable());
        return Optional.of(new BridgePlan(placements, length));
    }

    public record BridgePlan(List<BlockPos> placements, int length) {
        public BridgePlan {
            placements = placements == null ? List.of() : List.copyOf(placements);
            length = Math.max(0, length);
        }
    }
}
