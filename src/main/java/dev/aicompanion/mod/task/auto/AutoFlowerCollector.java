package dev.aicompanion.mod.task.auto;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.minecraft.registry.Registries;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

public final class AutoFlowerCollector {
    public static final int FLOWER_COLLECT_RADIUS = 6;
    private static final Set<String> FLOWER_IDS = Set.of("poppy", "dandelion", "blue_orchid", "cornflower", "allium", "azure_bluet");

    public List<BlockPos> findFlowers(ServerWorld world, BlockPos center, int radius) {
        if (world == null || center == null) {
            return List.of();
        }
        int safeRadius = Math.max(1, radius);
        List<BlockPos> flowers = new ArrayList<>();
        for (int x = -safeRadius; x <= safeRadius; x++) {
            for (int z = -safeRadius; z <= safeRadius; z++) {
                BlockPos pos = center.add(x, 0, z);
                String blockId = Registries.BLOCK.getId(world.getBlockState(pos).getBlock()).getPath();
                if (FLOWER_IDS.contains(blockId)) {
                    flowers.add(pos.toImmutable());
                }
            }
        }
        return List.copyOf(flowers);
    }
}
