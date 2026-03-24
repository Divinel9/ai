package dev.aicompanion.mod.gather.safety;

import java.util.List;
import java.util.Set;
import java.util.function.Function;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.util.math.BlockPos;

public final class HazardBlockChecker {
    public static final Set<String> HAZARD_BLOCKS = Set.of("cactus", "magma_block", "sweet_berry_bush");

    private HazardBlockChecker() {
    }

    public static HazardAssessment checkHazardBlocks(List<BlockPos> path, Function<BlockPos, BlockState> stateLookup) {
        if (path == null || path.isEmpty() || stateLookup == null) {
            return HazardAssessment.safe();
        }
        for (BlockPos pos : path) {
            if (pos == null) {
                continue;
            }
            BlockState state = stateLookup.apply(pos);
            if (state == null) {
                continue;
            }
            if (state.isOf(Blocks.CACTUS)) {
                return new HazardAssessment(true, "cactus", 3.0D, "gather:safety:hazard_detour:type=cactus");
            }
            if (state.isOf(Blocks.MAGMA_BLOCK)) {
                return new HazardAssessment(true, "magma_block", 3.0D, "gather:safety:hazard_detour:type=magma_block");
            }
            if (state.isOf(Blocks.SWEET_BERRY_BUSH)) {
                return new HazardAssessment(true, "sweet_berry_bush", 2.0D, "gather:safety:hazard_detour:type=sweet_berry_bush");
            }
        }
        return HazardAssessment.safe();
    }

    public record HazardAssessment(boolean shouldDetour, String hazardType, double scorePenalty, String statusCode) {
        public static HazardAssessment safe() {
            return new HazardAssessment(false, "", 0.0D, "");
        }
    }
}
