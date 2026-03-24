package dev.aicompanion.mod.gather;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

final class FarmingGrowthPredictor {
    static final double BASE_GROWTH_TICKS = 1200.0D;
    static final double LIGHT_BONUS_FACTOR = 0.1D;
    static final double HYDRATION_BONUS_FACTOR = 0.15D;
    static final int PREDICTION_HISTORY_SIZE = 20;
    private final Map<String, Long> averageGrowthTimeByCrop = new HashMap<>();

    void recordAverage(String cropType, long ticks) {
        if (cropType == null || cropType.isBlank()) {
            return;
        }
        this.averageGrowthTimeByCrop.put(cropType.toLowerCase(Locale.ROOT), Math.max(0L, ticks));
    }

    long predictHarvestTime(String cropType, long plantedTick) {
        long average = this.averageGrowthTimeByCrop.getOrDefault(normalize(cropType), 0L);
        return plantedTick + average;
    }

    String emitCode(String cropType, long harvestTick) {
        return "farm:predict:crop=" + normalize(cropType) + ":harvest_at=" + Math.max(0L, harvestTick);
    }

    long predictRemainingTicks(String cropType, int currentAge, int maxAge, int lightLevel, boolean hydrated) {
        int normalizedMaxAge = Math.max(1, maxAge);
        int remainingStages = Math.max(0, normalizedMaxAge - Math.max(0, currentAge));
        double basePerStage = averageGrowthTimeByCrop.getOrDefault(normalize(cropType), Math.round(BASE_GROWTH_TICKS));
        double bonus = 1.0D;
        if (lightLevel >= 12) {
            bonus -= LIGHT_BONUS_FACTOR;
        }
        if (hydrated) {
            bonus -= HYDRATION_BONUS_FACTOR;
        }
        return Math.max(0L, Math.round(remainingStages * basePerStage * Math.max(0.4D, bonus)));
    }

    private String normalize(String cropType) {
        return cropType == null || cropType.isBlank() ? "crop" : cropType.toLowerCase(Locale.ROOT);
    }
}
