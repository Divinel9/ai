package dev.aicompanion.mod.gather;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;

final class FarmingCropValueRanker {
    static final int DEFAULT_CROP_VALUE = 1;
    static final double FOOD_VALUE_WEIGHT = 0.3D;
    static final double TRADE_VALUE_WEIGHT = 0.3D;
    static final double GROWTH_SPEED_WEIGHT = 0.2D;
    static final double YIELD_WEIGHT = 0.2D;
    private static final Map<String, Integer> CROP_VALUES = Map.of(
        "carrot", 5,
        "potato", 4,
        "wheat", 3,
        "beetroot", 2
    );

    List<String> rankCropsByValue(List<String> availableCrops) {
        List<String> crops = availableCrops == null ? List.of() : availableCrops;
        return crops.stream()
            .map(this::normalize)
            .distinct()
            .sorted(Comparator.<String>comparingInt(this::valueOf).reversed().thenComparing(String::compareTo))
            .toList();
    }

    int valueOf(String cropType) {
        return CROP_VALUES.getOrDefault(normalize(cropType), DEFAULT_CROP_VALUE);
    }

    double scoreCrop(String cropType, double foodValue, double tradeValue, double growthSpeed, double yield) {
        double normalizedBase = valueOf(cropType);
        return normalizedBase
            + (foodValue * FOOD_VALUE_WEIGHT)
            + (tradeValue * TRADE_VALUE_WEIGHT)
            + (growthSpeed * GROWTH_SPEED_WEIGHT)
            + (yield * YIELD_WEIGHT);
    }

    String emitCode(String cropType, double score) {
        return "farm:crop_value:crop=" + normalize(cropType)
            + ":score=" + String.format(Locale.ROOT, "%.2f", Math.max(0.0D, score))
            + ":base=" + valueOf(cropType);
    }

    private String normalize(String cropType) {
        return cropType == null || cropType.isBlank() ? "crop" : cropType.toLowerCase(Locale.ROOT);
    }
}
