package dev.aicompanion.mod.gather;

import net.minecraft.block.BlockState;
import net.minecraft.registry.Registries;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

public final class MiningChunkScanner {
    public ChunkPlan scan(ServerWorld world, BlockPos focus, String query) {
        if (world == null || focus == null) {
            return new ChunkPlan(0, 0, "gather:mining:chunk:matches=0:chunks=0:query=none");
        }
        int baseChunkX = focus.getX() >> 4;
        int baseChunkZ = focus.getZ() >> 4;
        int matches = 0;
        int chunks = 0;
        String normalized = normalize(query);
        for (int chunkX = baseChunkX - 1; chunkX <= baseChunkX + 1; chunkX++) {
            for (int chunkZ = baseChunkZ - 1; chunkZ <= baseChunkZ + 1; chunkZ++) {
                chunks++;
                int minX = chunkX << 4;
                int minZ = chunkZ << 4;
                for (int x = minX; x < minX + 16; x++) {
                    for (int y = Math.max(world.getBottomY(), focus.getY() - 8); y <= Math.min(world.getHeight() + world.getBottomY() - 1, focus.getY() + 8); y++) {
                        for (int z = minZ; z < minZ + 16; z++) {
                            BlockState state = world.getBlockState(new BlockPos(x, y, z));
                            if (matches(state, normalized)) {
                                matches++;
                            }
                        }
                    }
                }
            }
        }
        String statusCode = "gather:mining:chunk:matches=" + matches
            + ":chunks=" + chunks
            + ":query=" + (normalized.isBlank() ? "none" : normalized);
        return new ChunkPlan(matches, chunks, statusCode);
    }

    private boolean matches(BlockState state, String query) {
        if (state == null || state.isAir()) {
            return false;
        }
        String blockId = Registries.BLOCK.getId(state.getBlock()).getPath();
        if (query.isBlank()) {
            return blockId.contains("ore") || blockId.contains("debris");
        }
        return blockId.contains(query) || ("netherite".equals(query) && blockId.contains("ancient_debris"));
    }

    private String normalize(String query) {
        if (query == null || query.isBlank()) {
            return "";
        }
        String normalized = query.toLowerCase(java.util.Locale.ROOT);
        return normalized.contains("ancient_debris") ? "netherite" : normalized;
    }

    public record ChunkPlan(int matches, int chunksScanned, String statusCode) {
        public ChunkPlan {
            matches = Math.max(0, matches);
            chunksScanned = Math.max(0, chunksScanned);
            statusCode = statusCode == null || statusCode.isBlank()
                ? "gather:mining:chunk:matches=0:chunks=0:query=none"
                : statusCode;
        }
    }
}
