package dev.aicompanion.mod.task.learning;

import java.util.HashMap;
import java.util.List;
import java.util.ArrayList;
import java.util.Locale;
import java.util.Map;
import java.util.Comparator;

public final class BuildEfficiencyLearner {
    public static final int BUILD_TYPE_CATEGORIES = 8;
    public static final int EFFICIENCY_HISTORY_SIZE = 20;
    public static final double WASTE_RATE_TARGET = 0.05D;
    private final Map<String, List<String>> buildOrders = new HashMap<>();
    private final Map<String, BuildStats> buildStats = new HashMap<>();

    public void record(String buildType, List<String> order) {
        record(buildType, order, 0, 0.0D, 0.0D);
    }

    public void record(String buildType, List<String> order, int durationTicks, double wasteRate, double reworkRate) {
        String normalizedType = normalize(buildType);
        if (normalizedType.isBlank() || order == null || order.isEmpty()) {
            return;
        }
        this.buildOrders.put(normalizedType, List.copyOf(order));
        this.buildStats.computeIfAbsent(normalizedType, ignored -> new BuildStats()).record(durationTicks, wasteRate, reworkRate, order);
    }

    public List<String> getBestOrder(String buildType) {
        return this.buildOrders.getOrDefault(normalize(buildType), List.of());
    }

    public double getEfficiencyScore(String buildType) {
        BuildStats stats = this.buildStats.get(normalize(buildType));
        return stats == null ? 0.0D : stats.efficiencyScore();
    }

    public String getPreferredBuildType() {
        return this.buildStats.entrySet().stream()
            .max(Map.Entry.comparingByValue(Comparator.comparingDouble(BuildStats::efficiencyScore)))
            .map(Map.Entry::getKey)
            .orElse("");
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }

    private static final class BuildStats {
        private int runs;
        private long totalDurationTicks;
        private double totalWasteRate;
        private double totalReworkRate;
        private final Map<String, Integer> stepFrequency = new HashMap<>();

        private void record(int durationTicks, double wasteRate, double reworkRate, List<String> order) {
            this.runs++;
            this.totalDurationTicks += Math.max(0, durationTicks);
            this.totalWasteRate += Math.max(0.0D, wasteRate);
            this.totalReworkRate += Math.max(0.0D, reworkRate);
            for (String step : order) {
                if (step != null && !step.isBlank()) {
                    this.stepFrequency.merge(step, 1, Integer::sum);
                }
            }
        }

        private double efficiencyScore() {
            if (this.runs <= 0) {
                return 0.0D;
            }
            double durationScore = this.totalDurationTicks <= 0L ? 1.0D : Math.min(1.0D, 1200.0D / (this.totalDurationTicks / (double) this.runs));
            double wastePenalty = Math.max(0.0D, (this.totalWasteRate / this.runs) - WASTE_RATE_TARGET);
            double reworkPenalty = Math.min(1.0D, this.totalReworkRate / this.runs);
            return Math.max(0.0D, (durationScore * 0.5D) + (1.0D - wastePenalty) * 0.3D + (1.0D - reworkPenalty) * 0.2D);
        }
    }
}
