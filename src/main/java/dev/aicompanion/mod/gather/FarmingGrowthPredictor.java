package dev.aicompanion.mod.gather;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

final class FarmingGrowthPredictor {
    static final double BASE_GROWTH_TICKS = 1200.0D;
    static final double LIGHT_BONUS_FACTOR = 0.1D;
    static final double HYDRATION_BONUS_FACTOR = 0.15D;
    static final double MIN_ENVIRONMENT_FACTOR = 0.45D;
    static final int PREDICTION_HISTORY_SIZE = 20;
    private static final Map<String, Long> DEFAULT_GROWTH_TICKS_BY_CROP = Map.of(
        "wheat", 4800L,
        "carrot", 4600L,
        "potato", 4400L,
        "beetroot", 5000L
    );

    record GrowthForecast(long harvestTick, long remainingTicks, double readinessRatio, String stageBand) {}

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

    long predictHarvestTime(String cropType, long plantedTick, int lightLevel, boolean hydrated, double soilModifier) {
        return Math.max(0L, plantedTick) + predictRemainingTicks(cropType, 0, defaultMaxAge(cropType), lightLevel, hydrated, soilModifier);
    }

    String emitCode(String cropType, long harvestTick) {
        return "farm:predict:crop=" + normalize(cropType) + ":harvest_at=" + Math.max(0L, harvestTick);
    }

    long predictRemainingTicks(String cropType, int currentAge, int maxAge, int lightLevel, boolean hydrated) {
        return predictRemainingTicks(cropType, currentAge, maxAge, lightLevel, hydrated, 1.0D);
    }

    long predictRemainingTicks(String cropType, int currentAge, int maxAge, int lightLevel, boolean hydrated, double soilModifier) {
        int normalizedMaxAge = Math.max(1, maxAge);
        int normalizedCurrentAge = Math.max(0, Math.min(normalizedMaxAge, currentAge));
        double progressRatio = normalizedCurrentAge / (double) normalizedMaxAge;
        double environmentFactor = 1.0D;
        if (lightLevel >= 12) {
            environmentFactor -= LIGHT_BONUS_FACTOR;
        } else if (lightLevel <= 7) {
            environmentFactor += LIGHT_BONUS_FACTOR;
        }
        if (hydrated) {
            environmentFactor -= HYDRATION_BONUS_FACTOR;
        } else {
            environmentFactor += HYDRATION_BONUS_FACTOR;
        }
        double normalizedSoilModifier = Math.max(0.65D, Math.min(1.35D, soilModifier));
        long totalGrowth = Math.round(resolveAverageGrowth(cropType) * Math.max(MIN_ENVIRONMENT_FACTOR, environmentFactor) / normalizedSoilModifier);
        return Math.max(0L, Math.round(totalGrowth * Math.max(0.0D, 1.0D - progressRatio)));
    }

    GrowthForecast forecast(String cropType, long plantedTick, long currentTick, int currentAge, int maxAge, int lightLevel, boolean hydrated, double soilModifier) {
        long remainingTicks = predictRemainingTicks(cropType, currentAge, maxAge, lightLevel, hydrated, soilModifier);
        long harvestTick = Math.max(Math.max(0L, currentTick), Math.max(0L, plantedTick)) + remainingTicks;
        double readinessRatio = Math.max(0.0D, Math.min(1.0D, maxAge <= 0 ? 0.0D : currentAge / (double) Math.max(1, maxAge)));
        return new GrowthForecast(harvestTick, remainingTicks, readinessRatio, stageBand(readinessRatio));
    }

    String emitForecast(String cropType, GrowthForecast forecast) {
        GrowthForecast normalizedForecast = forecast == null ? new GrowthForecast(0L, 0L, 0.0D, "seedling") : forecast;
        return "farm:growth_forecast:crop=" + normalize(cropType)
            + ":remaining=" + normalizedForecast.remainingTicks()
            + ":band=" + normalizedForecast.stageBand();
    }

    private String normalize(String cropType) {
        return cropType == null || cropType.isBlank() ? "crop" : cropType.toLowerCase(Locale.ROOT);
    }

    private long resolveAverageGrowth(String cropType) {
        String normalizedCropType = normalize(cropType);
        return this.averageGrowthTimeByCrop.getOrDefault(
            normalizedCropType,
            DEFAULT_GROWTH_TICKS_BY_CROP.getOrDefault(normalizedCropType, Math.round(BASE_GROWTH_TICKS * PREDICTION_HISTORY_SIZE / 5.0D))
        );
    }

    private int defaultMaxAge(String cropType) {
        return "beetroot".equals(normalize(cropType)) ? 3 : 7;
    }

    private String stageBand(double readinessRatio) {
        if (readinessRatio >= 0.85D) {
            return "near_mature";
        }
        if (readinessRatio >= 0.5D) {
            return "developing";
        }
        return "seedling";
    }
}
