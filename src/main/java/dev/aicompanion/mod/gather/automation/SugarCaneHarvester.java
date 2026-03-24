package dev.aicompanion.mod.gather.automation;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.util.math.BlockPos;

public final class SugarCaneHarvester {
    public static final int SUGAR_CANE_HARVEST_HEIGHT = 2;
    private static final int MAX_SCAN_HEIGHT = 8;

    private SugarCaneHarvester() {
    }

    public static List<BlockPos> harvestSugarCane(BlockPos farmPos, Function<BlockPos, BlockState> stateLookup) {
        if (farmPos == null || stateLookup == null) {
            return List.of();
        }
        BlockPos base = normalizeBase(farmPos, stateLookup);
        if (base == null) {
            return List.of();
        }
        List<BlockPos> caneColumn = new ArrayList<>();
        for (int offset = 0; offset < MAX_SCAN_HEIGHT; offset++) {
            BlockPos pos = base.up(offset);
            BlockState state = stateLookup.apply(pos);
            if (state == null || !state.isOf(Blocks.SUGAR_CANE)) {
                break;
            }
            caneColumn.add(pos.toImmutable());
        }
        if (caneColumn.size() < SUGAR_CANE_HARVEST_HEIGHT) {
            return List.of();
        }
        return caneColumn.stream().skip(1).toList();
    }

    private static BlockPos normalizeBase(BlockPos farmPos, Function<BlockPos, BlockState> stateLookup) {
        BlockPos probe = farmPos.toImmutable();
        for (int i = 0; i < MAX_SCAN_HEIGHT; i++) {
            BlockState below = stateLookup.apply(probe.down());
            if (below == null || !below.isOf(Blocks.SUGAR_CANE)) {
                break;
            }
            probe = probe.down();
        }
        BlockState state = stateLookup.apply(probe);
        return state != null && state.isOf(Blocks.SUGAR_CANE) ? probe : null;
    }
}
