package dev.aicompanion.mod.gather;

import java.util.List;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

final class FarmingFenceAutoRepair {
    static final int FENCE_REPAIR_PRIORITY = 2;
    static final int MAX_REPAIR_PER_TICK = 3;
    static final int FENCE_CRAFT_THRESHOLD = 4;

    private final FarmingFenceChecker fenceChecker = new FarmingFenceChecker();

    List<BlockPos> detectDamagedFence(BlockPos fieldMin, BlockPos fieldMax, ServerWorld world) {
        return List.copyOf(fenceChecker.validateFenceIntegrity(fieldMin, fieldMax, world));
    }

    List<String> planRepair(List<BlockPos> damaged) {
        if (damaged == null || damaged.isEmpty()) {
            return List.of();
        }
        return damaged.stream()
            .limit(MAX_REPAIR_PER_TICK)
            .map(pos -> "farm:fence_repair:priority=" + FENCE_REPAIR_PRIORITY
                + ":target=" + pos.getX() + "," + pos.getY() + "," + pos.getZ())
            .toList();
    }

    boolean shouldCraftFence(int availableFenceCount) {
        return Math.max(0, availableFenceCount) < FENCE_CRAFT_THRESHOLD;
    }
}
