package dev.aicompanion.mod.task.learning;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public final class BiomeStrategyLearner {
    public static final int BIOME_CATEGORIES = 15;
    public static final double STRATEGY_CONFIDENCE_MIN = 0.5D;
    public static final double BIOME_ENTRY_DETECT_RANGE = 16.0D;
    private final Map<String, Map<String, BiomeStrategyStats>> strategies = new HashMap<>();

    public void record(String biome, String action, String time) {
        record(biome, action, time, true);
    }

    public void record(String biome, String action, String time, boolean success) {
        String normalizedBiome = normalize(biome);
        String normalizedAction = normalize(action);
        String normalizedTime = normalize(time);
        if (normalizedBiome.isBlank() || normalizedAction.isBlank()) {
            return;
        }
        this.strategies
            .computeIfAbsent(normalizedBiome, ignored -> new HashMap<>())
            .computeIfAbsent(normalizedAction, ignored -> new BiomeStrategyStats(normalizedTime.isBlank() ? "day" : normalizedTime))
            .record(success);
    }

    public BiomeStrategy getStrategy(String biome) {
        String normalizedBiome = normalize(biome);
        return this.strategies.getOrDefault(normalizedBiome, Map.of()).entrySet().stream()
            .filter(entry -> entry.getValue().confidence() >= STRATEGY_CONFIDENCE_MIN)
            .max(Map.Entry.comparingByValue(java.util.Comparator.comparingDouble(BiomeStrategyStats::confidence)))
            .map(entry -> new BiomeStrategy(entry.getKey(), entry.getValue().time()))
            .orElse(new BiomeStrategy("", "day"));
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }

    public record BiomeStrategy(String action, String time) {}

    private static final class BiomeStrategyStats {
        private final String time;
        private int attempts;
        private int successes;

        private BiomeStrategyStats(String time) {
            this.time = time;
        }

        private void record(boolean success) {
            this.attempts++;
            if (success) {
                this.successes++;
            }
        }

        private double confidence() {
            return this.attempts <= 0 ? 0.0D : this.successes / (double) this.attempts;
        }

        private String time() {
            return this.time;
        }
    }
}
