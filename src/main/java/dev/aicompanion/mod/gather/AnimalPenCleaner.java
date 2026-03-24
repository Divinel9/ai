package dev.aicompanion.mod.gather;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

final class AnimalPenCleaner {
    static final int CLEANUP_INTERVAL_TICKS = 24000;

    record CleanupPlan(int debrisCount, int actionCount) {}

    List<BlockPos> assessCleanliness(BlockPos penMin, BlockPos penMax, ServerWorld world) {
        List<BlockPos> debris = new ArrayList<>();
        if (penMin == null || penMax == null || world == null) {
            return debris;
        }
        for (BlockPos pos : BlockPos.iterate(penMin, penMax)) {
            BlockState state = world.getBlockState(pos);
            if (isDebris(state)) {
                debris.add(pos.toImmutable());
            }
        }
        return debris;
    }

    CleanupPlan planCleanup(List<BlockPos> debris) {
        int count = debris == null ? 0 : debris.size();
        return new CleanupPlan(count, Math.min(count, 16));
    }

    String emitCode(CleanupPlan plan) {
        CleanupPlan safePlan = plan == null ? new CleanupPlan(0, 0) : plan;
        return "animal:cleanup:debris=" + Math.max(0, safePlan.debrisCount())
            + ":actions=" + Math.max(0, safePlan.actionCount());
    }

    private boolean isDebris(BlockState state) {
        if (state == null) {
            return false;
        }
        return state.isOf(Blocks.SHORT_GRASS)
            || state.isOf(Blocks.TALL_GRASS)
            || state.isOf(Blocks.FERN)
            || state.isOf(Blocks.LARGE_FERN)
            || state.isOf(Blocks.DEAD_BUSH);
    }
}
