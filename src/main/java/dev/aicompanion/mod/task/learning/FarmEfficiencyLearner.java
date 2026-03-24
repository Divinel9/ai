package dev.aicompanion.mod.task.learning;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public final class FarmEfficiencyLearner {
    public static final int CROP_TYPES = 10;
    public static final int GROWTH_SAMPLE_SIZE = 20;
    public static final double YIELD_OPTIMIZATION_TARGET = 0.9D;
    private final Map<String, Integer> harvests = new HashMap<>();
    private final Map<String, Integer> harvestCounts = new HashMap<>();
    private final Map<String, GrowthStats> growthStats = new HashMap<>();
    private final Map<String, Map<String, Integer>> cropBiomeWins = new HashMap<>();
    private final Map<String, Map<String, Integer>> cropWeatherWins = new HashMap<>();

    public void record(String crop, int yield) {
        record(crop, yield, 0, "", "");
    }

    public void record(String crop, int yield, int growthTicks, String biome, String weather) {
        String normalizedCrop = normalize(crop);
        if (normalizedCrop.isBlank()) {
            return;
        }
        this.harvests.merge(normalizedCrop, Math.max(0, yield), Integer::sum);
        this.harvestCounts.merge(normalizedCrop, 1, Integer::sum);
        this.growthStats.computeIfAbsent(normalizedCrop, ignored -> new GrowthStats()).record(growthTicks, yield);
        if (!normalize(biome).isBlank()) {
            this.cropBiomeWins.computeIfAbsent(normalizedCrop, ignored -> new HashMap<>()).merge(normalize(biome), Math.max(1, yield), Integer::sum);
        }
        if (!normalize(weather).isBlank()) {
            this.cropWeatherWins.computeIfAbsent(normalizedCrop, ignored -> new HashMap<>()).merge(normalize(weather), Math.max(1, yield), Integer::sum);
        }
    }

    public String getBestCrop() {
        return this.harvests.entrySet().stream().max(Map.Entry.comparingByValue()).map(Map.Entry::getKey).orElse("");
    }

    public double getAverageYield(String crop) {
        String normalizedCrop = normalize(crop);
        int total = this.harvests.getOrDefault(normalizedCrop, 0);
        int count = this.harvestCounts.getOrDefault(normalizedCrop, 0);
        if (count <= 0) {
            return 0.0D;
        }
        return total / (double) count;
    }

    public double getEfficiency(String crop) {
        GrowthStats stats = this.growthStats.get(normalize(crop));
        double yieldScore = Math.max(0.0D, Math.min(1.0D, getAverageYield(crop) / 20.0D));
        double speedScore = stats == null ? 0.5D : stats.speedScore();
        return Math.max(0.0D, Math.min(1.0D, (yieldScore * 0.7D) + (speedScore * 0.3D)));
    }

    public String suggestCrop(String biome) {
        return suggestCrop(biome, "");
    }

    public String suggestCrop(String biome, String weather) {
        String normalizedBiome = normalize(biome);
        String normalizedWeather = normalize(weather);
        return this.harvestCounts.keySet().stream()
            .max(java.util.Comparator.comparingDouble(crop -> cropScore(crop, normalizedBiome, normalizedWeather)))
            .orElseGet(() -> getBestCrop().isBlank() ? "wheat" : getBestCrop());
    }

    public int getTotalHarvests() {
        return this.harvestCounts.values().stream().mapToInt(Integer::intValue).sum();
    }

    private double cropScore(String crop, String biome, String weather) {
        double efficiency = getEfficiency(crop);
        double biomeScore = this.cropBiomeWins.getOrDefault(crop, Map.of()).getOrDefault(biome, 0);
        double weatherScore = this.cropWeatherWins.getOrDefault(crop, Map.of()).getOrDefault(weather, 0);
        return efficiency + (biomeScore * 0.01D) + (weatherScore * 0.01D);
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }

    private static final class GrowthStats {
        private int samples;
        private long totalGrowthTicks;
        private int totalYield;

        private void record(int growthTicks, int yield) {
            this.samples++;
            this.totalGrowthTicks += Math.max(0, growthTicks);
            this.totalYield += Math.max(0, yield);
        }

        private double speedScore() {
            if (this.samples <= 0) {
                return 0.5D;
            }
            double averageTicks = this.totalGrowthTicks <= 0L ? 1.0D : this.totalGrowthTicks / (double) this.samples;
            return Math.max(0.0D, Math.min(1.0D, 1200.0D / averageTicks));
        }
    }
}
