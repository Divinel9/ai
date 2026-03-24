package dev.aicompanion.mod.gather.stats;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import net.minecraft.util.math.BlockPos;

public final class AreaResourceDensity {
    static final int HIGH_DENSITY_THRESHOLD = 20;
    static final int MEDIUM_DENSITY_THRESHOLD = 8;
    static final int LOW_DENSITY_THRESHOLD = 1;

    private final Map<Long, Map<String, Integer>> resourcesByChunk = new HashMap<>();

    public void recordResource(BlockPos pos, String itemId) {
        if (pos == null || itemId == null || itemId.isBlank()) {
            return;
        }
        this.resourcesByChunk.computeIfAbsent(chunkKey(pos), ignored -> new HashMap<>())
            .merge(normalize(itemId), 1, Integer::sum);
    }

    public String getDensity(BlockPos area) {
        if (area == null) {
            return "none";
        }
        int highest = this.resourcesByChunk.getOrDefault(chunkKey(area), Map.of()).values().stream()
            .mapToInt(Integer::intValue)
            .max()
            .orElse(0);
        return densityLabel(highest);
    }

    public String getDensity(BlockPos area, String itemId) {
        if (area == null || itemId == null || itemId.isBlank()) {
            return "none";
        }
        int hits = this.resourcesByChunk.getOrDefault(chunkKey(area), Map.of()).getOrDefault(normalize(itemId), 0);
        return densityLabel(hits);
    }

    public double densityScore(BlockPos area, String itemId) {
        if (area == null) {
            return 0.0D;
        }
        String density = (itemId == null || itemId.isBlank() || "resource".equals(normalize(itemId)))
            ? getDensity(area)
            : getDensity(area, itemId);
        return switch (density) {
            case "high" -> 3.0D;
            case "medium" -> 2.0D;
            case "low" -> 1.0D;
            default -> 0.0D;
        };
    }

    private static String densityLabel(int hits) {
        if (hits >= HIGH_DENSITY_THRESHOLD) {
            return "high";
        }
        if (hits >= MEDIUM_DENSITY_THRESHOLD) {
            return "medium";
        }
        if (hits >= LOW_DENSITY_THRESHOLD) {
            return "low";
        }
        return "none";
    }

    private static long chunkKey(BlockPos pos) {
        long chunkX = pos.getX() >> 4;
        long chunkZ = pos.getZ() >> 4;
        return (chunkX << 32) ^ (chunkZ & 0xffffffffL);
    }

    private static String normalize(String itemId) {
        return itemId.toLowerCase(Locale.ROOT).replace("minecraft:", "");
    }
}
