package dev.aicompanion.mod.task.auto;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.block.BlockState;
import net.minecraft.registry.Registries;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

public final class AutoSurfaceOreMiner {
    public static final int SURFACE_ORE_RADIUS = 12;

    public List<BlockPos> findSurfaceOres(ServerWorld world, BlockPos center, int radius) {
        if (world == null || center == null) {
            return List.of();
        }
        int safeRadius = Math.max(1, radius);
        List<BlockPos> ores = new ArrayList<>();
        for (int x = -safeRadius; x <= safeRadius; x++) {
            for (int y = -2; y <= 2; y++) {
                for (int z = -safeRadius; z <= safeRadius; z++) {
                    BlockPos pos = center.add(x, y, z);
                    BlockState state = world.getBlockState(pos);
                    String blockId = Registries.BLOCK.getId(state.getBlock()).getPath();
                    if (blockId.contains("ore") && hasExposedFace(world, pos)) {
                        ores.add(pos.toImmutable());
                    }
                }
            }
        }
        return List.copyOf(ores);
    }

    private static boolean hasExposedFace(ServerWorld world, BlockPos pos) {
        return world.getBlockState(pos.up()).isAir()
            || world.getBlockState(pos.down()).isAir()
            || world.getBlockState(pos.north()).isAir()
            || world.getBlockState(pos.south()).isAir()
            || world.getBlockState(pos.east()).isAir()
            || world.getBlockState(pos.west()).isAir();
    }
}
