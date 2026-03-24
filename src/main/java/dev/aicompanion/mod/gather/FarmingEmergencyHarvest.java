package dev.aicompanion.mod.gather;

import java.util.LinkedHashSet;
import java.util.Set;
import net.minecraft.block.BlockState;
import net.minecraft.block.CropBlock;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

final class FarmingEmergencyHarvest {
    static final int EMERGENCY_DETECTION_RADIUS = 8;

    Set<BlockPos> triggerEmergencyHarvest(BlockPos threatened, ServerWorld world) {
        if (threatened == null || world == null) {
            return Set.of();
        }
        Set<BlockPos> harvestTargets = new LinkedHashSet<>();
        for (BlockPos pos : BlockPos.iterate(threatened.add(-EMERGENCY_DETECTION_RADIUS, -1, -EMERGENCY_DETECTION_RADIUS), threatened.add(EMERGENCY_DETECTION_RADIUS, 1, EMERGENCY_DETECTION_RADIUS))) {
            BlockState state = world.getBlockState(pos);
            if (state.getBlock() instanceof CropBlock crop && crop.isMature(state)) {
                harvestTargets.add(pos.toImmutable());
            }
        }
        return Set.copyOf(harvestTargets);
    }

    String emitCode(int count) {
        return "farm:emergency_harvest:targets=" + Math.max(0, count);
    }
}
