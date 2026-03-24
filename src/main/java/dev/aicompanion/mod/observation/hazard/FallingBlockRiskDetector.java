package dev.aicompanion.mod.observation.hazard;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

public final class FallingBlockRiskDetector {
    public static final int FALLING_CHECK_RADIUS = 8;

    public List<BlockPos> detectFallingRisks(ServerWorld world, BlockPos pos, int radius) {
        if (world == null || pos == null) {
            return List.of();
        }
        int safeRadius = Math.max(1, radius);
        List<BlockPos> risks = new ArrayList<>();
        for (int dx = -safeRadius; dx <= safeRadius; dx++) {
            for (int dz = -safeRadius; dz <= safeRadius; dz++) {
                BlockPos base = pos.add(dx, 0, dz);
                BlockPos above = base.up();
                if (isFallingRisk(world.getBlockState(above), world.getBlockState(base))) {
                    risks.add(above.toImmutable());
                }
            }
        }
        return List.copyOf(risks);
    }

    static boolean isFallingRisk(BlockState above, BlockState support) {
        if (above == null || support == null) {
            return false;
        }
        boolean fallingBlock = above.isOf(Blocks.SAND)
            || above.isOf(Blocks.RED_SAND)
            || above.isOf(Blocks.GRAVEL)
            || above.isOf(Blocks.ANVIL)
            || above.isOf(Blocks.CHIPPED_ANVIL)
            || above.isOf(Blocks.DAMAGED_ANVIL)
            || above.isOf(Blocks.WHITE_CONCRETE_POWDER)
            || above.isOf(Blocks.RED_CONCRETE_POWDER)
            || above.isOf(Blocks.BLACK_CONCRETE_POWDER);
        return fallingBlock && support.isAir();
    }
}
