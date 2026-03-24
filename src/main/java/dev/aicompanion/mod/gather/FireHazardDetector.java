package dev.aicompanion.mod.gather;

import java.util.Optional;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

public final class FireHazardDetector {
    static final int FIRE_SCAN_RADIUS = 4;

    private FireHazardDetector() {
    }

    public static Optional<String> detectFireHazard(ServerWorld world, BlockPos center) {
        if (world == null || center == null) {
            return Optional.empty();
        }
        if (BiomeDetector.detectBiome(world, center) == BiomeDetector.BiomeCategory.NETHER) {
            return Optional.of("env:hazard:nether_fire_ambient");
        }
        for (BlockPos pos : BlockPos.iterateOutwards(center, FIRE_SCAN_RADIUS, FIRE_SCAN_RADIUS, FIRE_SCAN_RADIUS)) {
            BlockState state = world.getBlockState(pos);
            if (isLavaBlock(state)) {
                return Optional.of("env:hazard:lava_nearby");
            }
            if (isFireBlock(state)) {
                return Optional.of("env:hazard:fire_nearby");
            }
        }
        return Optional.empty();
    }

    public static boolean isLavaBlock(BlockState state) {
        return state != null && (state.isOf(Blocks.LAVA) || state.isOf(Blocks.LAVA_CAULDRON));
    }

    public static boolean isFireBlock(BlockState state) {
        return state != null && (state.isOf(Blocks.FIRE) || state.isOf(Blocks.SOUL_FIRE));
    }
}
