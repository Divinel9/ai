package dev.aicompanion.mod.memory.prediction;

import dev.aicompanion.mod.memory.MemoryEvent;
import dev.aicompanion.mod.memory.MemorySystem;
import java.util.Comparator;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;
import net.minecraft.util.math.BlockPos;

public final class ResourceRecommender {
    private ResourceRecommender() {
    }

    public static String recommendResourceLocation(MemorySystem memorySystem, String itemId) {
        if (memorySystem == null || itemId == null || itemId.isBlank()) {
            return "";
        }
        String normalized = itemId.toLowerCase(Locale.ROOT).replace("minecraft:", "");
        Map<Long, Long> hitsByChunk = memorySystem.snapshot().stream()
            .filter(event -> event.position() != null)
            .filter(event -> event.summary() != null && event.summary().contains("item=" + normalized))
            .collect(Collectors.groupingBy(ResourceRecommender::chunkKey, Collectors.counting()));
        Map.Entry<Long, Long> best = hitsByChunk.entrySet().stream()
            .max(Map.Entry.comparingByValue())
            .orElse(null);
        if (best == null) {
            return "";
        }
        int chunkX = (int) (best.getKey() >> 32);
        int chunkZ = (int) (long) best.getKey();
        return "memory:recommend:item=" + normalized + ":chunk=" + chunkX + "," + chunkZ;
    }

    private static long chunkKey(MemoryEvent event) {
        BlockPos pos = event.position();
        long chunkX = pos.getX() >> 4;
        long chunkZ = pos.getZ() >> 4;
        return (chunkX << 32) ^ (chunkZ & 0xffffffffL);
    }
}
