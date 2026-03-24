package dev.aicompanion.mod.gather;

import java.util.Locale;
import java.util.Map;

final class FarmingYieldPredictor {
    static final double YIELD_BASE_MULTIPLIER = 1.0D;
    private static final Map<String, Double> YIELD_RATE_BY_CROP = Map.of(
        "wheat", 1.8D,
        "carrot", 2.5D,
        "potato", 2.7D,
        "beetroot", 1.2D
    );

    int predictYield(FarmingTaskController.FieldBounds field, String cropType) {
        if (field == null || field.area() <= 0) {
            return 0;
        }
        double rate = YIELD_RATE_BY_CROP.getOrDefault(normalize(cropType), 1.0D);
        return Math.max(0, (int) Math.round(field.area() * rate));
    }

    int predictYield(String cropType, int fieldArea, double soilQuality) {
        int normalizedArea = Math.max(0, fieldArea);
        double rate = YIELD_RATE_BY_CROP.getOrDefault(normalize(cropType), YIELD_BASE_MULTIPLIER);
        double qualityMultiplier = Math.max(0.0D, soilQuality);
        return Math.max(0, (int) Math.round(normalizedArea * rate * qualityMultiplier));
    }

    String emitCode(String cropType, int predictedYield) {
        return "farm:yield_predict:crop=" + normalize(cropType) + ":count=" + Math.max(0, predictedYield);
    }

    private String normalize(String cropType) {
        return cropType == null || cropType.isBlank() ? "crop" : cropType.toLowerCase(Locale.ROOT);
    }
}
