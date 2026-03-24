package dev.aicompanion.mod.task.auto;

import dev.aicompanion.mod.memory.MemorySystem;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.math.BlockPos;

public final class AutoMappingProgress {
    public static final int MAP_CHUNK_RADIUS = 8;
    private final MemorySystem memorySystem;

    public AutoMappingProgress(MemorySystem memorySystem) {
        this.memorySystem = memorySystem;
    }

    public float getExplorationPercent(BlockPos center, int radius) {
        if (center == null || memorySystem == null) {
            return 0.0f;
        }
        int safeRadius = Math.max(1, radius);
        int total = 0;
        int visited = 0;
        for (int x = 0; x < safeRadius * 2; x++) {
            for (int z = 0; z < safeRadius * 2; z++) {
                total++;
                if (memorySystem.hasVisited(center.add(x * 16, 0, z * 16))) {
                    visited++;
                }
            }
        }
        return total == 0 ? 0.0f : (float) visited / (float) total;
    }

    public List<BlockPos> getUnexploredChunks(BlockPos center, int radius) {
        if (center == null || memorySystem == null) {
            return List.of();
        }
        int safeRadius = Math.max(1, radius);
        List<BlockPos> unexplored = new ArrayList<>();
        for (int x = -safeRadius; x <= safeRadius; x++) {
            for (int z = -safeRadius; z <= safeRadius; z++) {
                BlockPos chunkAnchor = center.add(x * 16, 0, z * 16);
                if (!memorySystem.hasVisited(chunkAnchor)) {
                    unexplored.add(chunkAnchor.toImmutable());
                }
            }
        }
        return List.copyOf(unexplored);
    }
}
