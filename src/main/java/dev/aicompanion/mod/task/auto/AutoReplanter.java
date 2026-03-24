package dev.aicompanion.mod.task.auto;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

public final class AutoReplanter {
    public static final int REPLANT_SCAN_RADIUS = 12;

    public List<BlockPos> findReplantTargets(ServerWorld world, BlockPos farmCenter, int radius) {
        if (world == null || farmCenter == null) {
            return List.of();
        }
        int safeRadius = Math.max(1, radius);
        List<BlockPos> targets = new ArrayList<>();
        for (int x = -safeRadius; x <= safeRadius; x++) {
            for (int z = -safeRadius; z <= safeRadius; z++) {
                BlockPos farmland = farmCenter.add(x, 0, z);
                if (world.getBlockState(farmland).isOf(Blocks.FARMLAND) && world.getBlockState(farmland.up()).isAir()) {
                    targets.add(farmland.up().toImmutable());
                }
            }
        }
        return List.copyOf(targets);
    }
}
