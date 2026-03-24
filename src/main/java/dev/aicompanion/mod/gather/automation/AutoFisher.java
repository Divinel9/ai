package dev.aicompanion.mod.gather.automation;

import java.util.function.Function;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.util.math.BlockPos;

public final class AutoFisher {
    public static final int FISHING_TIMEOUT_TICKS = 600;

    private AutoFisher() {
    }

    public static String startFishing(BlockPos waterPos, Function<BlockPos, BlockState> stateLookup) {
        if (waterPos == null || stateLookup == null) {
            return "";
        }
        BlockState state = stateLookup.apply(waterPos);
        if (state == null || !state.isOf(Blocks.WATER)) {
            return "";
        }
        return "gather:auto:fishing:start:timeout=" + FISHING_TIMEOUT_TICKS;
    }
}
