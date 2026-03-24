package dev.aicompanion.mod.gather;

import java.util.Set;
import net.minecraft.block.BlockState;
import net.minecraft.registry.Registries;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

public final class FallingBlockDetector {
    private static final Set<String> FALLING_BLOCK_TYPES = Set.of("sand", "gravel", "red_sand", "suspicious_sand", "suspicious_gravel");

    private FallingBlockDetector() {
    }

    public static boolean hasFallingBlockAbove(ServerWorld world, BlockPos pos) {
        if (world == null || pos == null) {
            return false;
        }
        return isFallingBlock(world.getBlockState(pos.up()));
    }

    public static boolean isFallingBlock(BlockState state) {
        if (state == null) {
            return false;
        }
        return FALLING_BLOCK_TYPES.contains(Registries.BLOCK.getId(state.getBlock()).getPath());
    }

    public static String warningCode() {
        return "env:hazard:falling_block_above";
    }
}
