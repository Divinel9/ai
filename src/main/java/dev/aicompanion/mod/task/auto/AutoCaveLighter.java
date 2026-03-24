package dev.aicompanion.mod.task.auto;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

public final class AutoCaveLighter {
    public static final int CAVE_LIGHT_INTERVAL = 8;

    public List<BlockPos> planLighting(ServerWorld world, BlockPos caveEntrance, int depth) {
        if (caveEntrance == null) {
            return List.of();
        }
        int safeDepth = Math.max(0, depth);
        List<BlockPos> placements = new ArrayList<>();
        for (int i = 0; i <= safeDepth; i += CAVE_LIGHT_INTERVAL) {
            placements.add(caveEntrance.add(0, 0, -i).toImmutable());
        }
        return List.copyOf(placements);
    }
}
