package dev.aicompanion.mod.task.auto;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.util.math.BlockPos;

public final class AutoExploredMarker {
    public static final int EXPLORED_CHUNK_RESOLUTION = 16;

    private final Map<Long, Long> exploredChunks = new LinkedHashMap<>();

    public void markExplored(BlockPos pos, long gameTick) {
        if (pos == null) {
            return;
        }
        this.exploredChunks.put(chunkKey(pos), Math.max(0L, gameTick));
    }

    public boolean isExplored(BlockPos pos) {
        return pos != null && this.exploredChunks.containsKey(chunkKey(pos));
    }

    private static long chunkKey(BlockPos pos) {
        long chunkX = Math.floorDiv(pos.getX(), EXPLORED_CHUNK_RESOLUTION);
        long chunkZ = Math.floorDiv(pos.getZ(), EXPLORED_CHUNK_RESOLUTION);
        return (chunkX << 32) ^ (chunkZ & 0xffffffffL);
    }
}
