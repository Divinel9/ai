package dev.aicompanion.mod.gather;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

final class FarmingStatsCollector {
    static final int STATS_HISTORY_MAX = 100;
    static final int STATS_UPDATE_INTERVAL = 600;
    static final int HISTORY_SIZE = 100;
    static final int YIELD_MOVING_AVERAGE_WINDOW = 10;
    private final Map<String, Integer> totalYieldByCrop = new HashMap<>();
    private final Map<String, Integer> harvestCountByCrop = new HashMap<>();
    private final Map<String, Integer> fieldHarvestCounts = new HashMap<>();
    private final Map<String, Integer> fieldTotalYield = new HashMap<>();
    private final Map<String, Long> fieldTotalGrowthTicks = new HashMap<>();
    private final Map<String, java.util.Deque<Integer>> recentYieldByCrop = new HashMap<>();

    void recordHarvest(String cropType, int yield) {
        String normalized = normalize(cropType);
        this.totalYieldByCrop.merge(normalized, Math.max(0, yield), Integer::sum);
        this.harvestCountByCrop.merge(normalized, 1, Integer::sum);
        this.recentYieldByCrop.computeIfAbsent(normalized, ignored -> new java.util.ArrayDeque<>()).addLast(Math.max(0, yield));
        while (this.recentYieldByCrop.get(normalized).size() > YIELD_MOVING_AVERAGE_WINDOW) {
            this.recentYieldByCrop.get(normalized).removeFirst();
        }
    }

    double getYieldPerHarvest(String cropType) {
        String normalized = normalize(cropType);
        int total = this.totalYieldByCrop.getOrDefault(normalized, 0);
        int count = this.harvestCountByCrop.getOrDefault(normalized, 0);
        return count <= 0 ? 0.0D : total / (double) count;
    }

    void recordFieldHarvest(String fieldId, int yield, long growthTicks) {
        String normalized = normalize(fieldId);
        this.fieldHarvestCounts.merge(normalized, 1, Integer::sum);
        this.fieldTotalYield.merge(normalized, Math.max(0, yield), Integer::sum);
        this.fieldTotalGrowthTicks.merge(normalized, Math.max(0L, growthTicks), Long::sum);
    }

    FieldStats collectFieldStats(String fieldId) {
        String normalized = normalize(fieldId);
        int harvests = this.fieldHarvestCounts.getOrDefault(normalized, 0);
        int totalYield = this.fieldTotalYield.getOrDefault(normalized, 0);
        long totalGrowthTicks = this.fieldTotalGrowthTicks.getOrDefault(normalized, 0L);
        long averageGrowthTicks = harvests <= 0 ? 0L : totalGrowthTicks / harvests;
        return new FieldStats(normalized, harvests, totalYield, averageGrowthTicks);
    }

    String emitCode(String cropType) {
        String normalized = normalize(cropType);
        return "farm:stats:crop=" + normalized
            + ":avg_yield=" + String.format(Locale.ROOT, "%.1f", getYieldPerHarvest(normalized))
            + ":total=" + this.totalYieldByCrop.getOrDefault(normalized, 0);
    }

    double movingAverageYield(String cropType) {
        java.util.Deque<Integer> recent = this.recentYieldByCrop.get(normalize(cropType));
        if (recent == null || recent.isEmpty()) {
            return 0.0D;
        }
        return recent.stream().mapToInt(Integer::intValue).average().orElse(0.0D);
    }

    record FieldStats(String fieldId, int harvestCount, int totalYield, long averageGrowthTicks) {}

    private String normalize(String cropType) {
        return cropType == null || cropType.isBlank() ? "crop" : cropType.toLowerCase(Locale.ROOT);
    }
}
