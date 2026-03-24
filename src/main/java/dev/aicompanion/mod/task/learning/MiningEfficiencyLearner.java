package dev.aicompanion.mod.task.learning;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public final class MiningEfficiencyLearner {
    public static final int Y_LEVEL_BUCKETS = 10;
    public static final int BIOME_HISTORY_SIZE = 20;
    public static final double ORE_FIND_RATE_SMOOTHING = 0.3D;
    private final Map<String, Integer> optimalDepths = new HashMap<>();
    private final Map<String, Map<Integer, Integer>> oreDepthCounts = new HashMap<>();
    private final Map<String, Map<String, Integer>> oreBiomeCounts = new HashMap<>();
    private final Map<String, ToolStats> toolStats = new HashMap<>();

    public void record(String oreType, int depth) {
        recordObservation(oreType, depth, "", "", 0);
    }

    public void recordObservation(String oreType, int depth, String biome, String tool, int miningTicks) {
        String normalizedOre = normalize(oreType);
        if (normalizedOre.isBlank()) {
            return;
        }
        int bucket = depthBucket(depth);
        this.oreDepthCounts.computeIfAbsent(normalizedOre, ignored -> new HashMap<>()).merge(bucket, 1, Integer::sum);
        if (!normalize(biome).isBlank()) {
            this.oreBiomeCounts.computeIfAbsent(normalizedOre, ignored -> new HashMap<>()).merge(normalize(biome), 1, Integer::sum);
        }
        if (!normalize(tool).isBlank()) {
            this.toolStats.computeIfAbsent(normalize(tool), ignored -> new ToolStats()).record(miningTicks);
        }
        this.optimalDepths.put(normalizedOre, depth);
    }

    public int getOptimalDepth(String oreType) {
        return this.optimalDepths.getOrDefault(normalize(oreType), -54);
    }

    public String getPreferredBiome(String oreType) {
        return this.oreBiomeCounts.getOrDefault(normalize(oreType), Map.of()).entrySet().stream()
            .max(Map.Entry.comparingByValue())
            .map(Map.Entry::getKey)
            .orElse("");
    }

    public String getBestTool() {
        return this.toolStats.entrySet().stream()
            .max(Map.Entry.comparingByValue(java.util.Comparator.comparingDouble(ToolStats::speedScore)))
            .map(Map.Entry::getKey)
            .orElse("");
    }

    private int preferredDepth(String oreType) {
        return this.oreDepthCounts.getOrDefault(oreType, Map.of()).entrySet().stream()
            .max(Map.Entry.comparingByValue())
            .map(entry -> (entry.getKey() * Y_LEVEL_BUCKETS) - (Y_LEVEL_BUCKETS / 2))
            .orElse(-54);
    }

    private int depthBucket(int depth) {
        return Math.floorDiv(depth, Y_LEVEL_BUCKETS);
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }

    private static final class ToolStats {
        private int samples;
        private long totalTicks;

        private void record(int miningTicks) {
            this.samples++;
            this.totalTicks += Math.max(1, miningTicks);
        }

        private double speedScore() {
            return this.samples <= 0 ? 0.0D : this.samples / (double) this.totalTicks;
        }
    }
}
