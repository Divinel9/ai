package dev.aicompanion.mod.observation.scanner;

import java.util.List;

public final class TerrainProfiler {
    public static final int PROFILE_LENGTH = 32;
    public static final int STEEP_THRESHOLD = 3;

    public String classify(List<Integer> heights) {
        if (heights == null || heights.size() < 2) {
            return "flat";
        }
        int min = heights.stream().mapToInt(Integer::intValue).min().orElse(0);
        int max = heights.stream().mapToInt(Integer::intValue).max().orElse(0);
        if (max - min >= STEEP_THRESHOLD) {
            return heights.get(heights.size() - 1) > heights.get(0) ? "uphill" : "downhill";
        }
        return "flat";
    }

    public String profile(int avgHeight, int heightVariance, String dominantBlock, String biome) {
        return "observation:terrain:avg=" + avgHeight
            + ":variance=" + Math.max(0, heightVariance)
            + ":block=" + (dominantBlock == null ? "unknown" : dominantBlock)
            + ":type=" + getTerrainType(heightVariance, biome);
    }

    public double getSlope(int heightDiff, int distance) {
        int safeDistance = Math.max(1, distance);
        return Math.max(0.0D, heightDiff / (double) safeDistance);
    }

    public boolean isBuildable(int heightVariance, String dominantBlock) {
        String block = dominantBlock == null ? "" : dominantBlock.toLowerCase(java.util.Locale.ROOT);
        return heightVariance <= STEEP_THRESHOLD && !block.contains("lava") && !block.contains("water");
    }

    public String getTerrainType(int variance, String biome) {
        String normalizedBiome = biome == null ? "" : biome.toLowerCase(java.util.Locale.ROOT);
        if (variance >= 8 || normalizedBiome.contains("mountain")) {
            return "mountainous";
        }
        if (variance >= 5) {
            return "hilly";
        }
        if (variance >= STEEP_THRESHOLD) {
            return "cliff";
        }
        return "flat";
    }
}
