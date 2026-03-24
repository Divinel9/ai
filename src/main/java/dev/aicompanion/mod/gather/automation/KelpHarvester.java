package dev.aicompanion.mod.gather.automation;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.util.math.BlockPos;

public final class KelpHarvester {
    public static final int KELP_HARVEST_RADIUS = 8;

    private KelpHarvester() {
    }

    public static List<BlockPos> harvestKelp(BlockPos waterArea, int radius, Function<BlockPos, BlockState> stateLookup) {
        if (waterArea == null || stateLookup == null) {
            return List.of();
        }
        int safeRadius = radius <= 0 ? KELP_HARVEST_RADIUS : Math.min(radius, KELP_HARVEST_RADIUS);
        List<BlockPos> targets = new ArrayList<>();
        for (BlockPos pos : BlockPos.iterateOutwards(waterArea, safeRadius, 2, safeRadius)) {
            BlockState state = stateLookup.apply(pos);
            if (state == null) {
                continue;
            }
            if (state.isOf(Blocks.KELP) || state.isOf(Blocks.KELP_PLANT) || state.isOf(Blocks.SEAGRASS) || state.isOf(Blocks.TALL_SEAGRASS)) {
                targets.add(pos.toImmutable());
            }
        }
        return targets.stream().distinct().toList();
    }
}
