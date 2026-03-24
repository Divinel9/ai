package dev.aicompanion.mod.gather.automation;

import java.util.function.Function;
import net.minecraft.block.BeehiveBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.util.math.BlockPos;

public final class HoneyHarvester {
    public static final int HONEY_LEVEL_MAX = 5;
    private static final int HONEYCOMB_COUNT = 3;

    private HoneyHarvester() {
    }

    public static HoneyHarvestPlan harvestHoney(BlockPos beehivePos, Function<BlockPos, BlockState> stateLookup) {
        if (beehivePos == null || stateLookup == null) {
            return HoneyHarvestPlan.unavailable();
        }
        BlockState state = stateLookup.apply(beehivePos);
        if (state == null || (!state.isOf(Blocks.BEEHIVE) && !state.isOf(Blocks.BEE_NEST))) {
            return HoneyHarvestPlan.unavailable();
        }
        int honeyLevel = state.contains(BeehiveBlock.HONEY_LEVEL) ? state.get(BeehiveBlock.HONEY_LEVEL) : 0;
        if (honeyLevel < HONEY_LEVEL_MAX) {
            return new HoneyHarvestPlan(false, 0, "gather:auto:honey:wait:level=" + honeyLevel);
        }
        BlockState below = stateLookup.apply(beehivePos.down());
        if (below == null || !below.isOf(Blocks.CAMPFIRE)) {
            return new HoneyHarvestPlan(false, 0, "gather:auto:honey:blocked_smoke");
        }
        return new HoneyHarvestPlan(true, HONEYCOMB_COUNT, "gather:auto:honey:ready");
    }

    public record HoneyHarvestPlan(boolean ready, int harvestCount, String statusCode) {
        public static HoneyHarvestPlan unavailable() {
            return new HoneyHarvestPlan(false, 0, "");
        }
    }
}
