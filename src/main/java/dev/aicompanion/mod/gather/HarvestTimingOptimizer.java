package dev.aicompanion.mod.gather;

import java.util.Locale;
import java.util.Map;

final class HarvestTimingOptimizer {
    static final Map<String, Integer> MAX_AGES = Map.of(
        "wheat", 7,
        "carrot", 7,
        "potato", 7,
        "beetroot", 3
    );

    boolean isReady(String cropType, int age) {
        return age >= getMaxAge(cropType);
    }

    int getMaxAge(String cropType) {
        if (cropType == null || cropType.isBlank()) {
            return 7;
        }
        return MAX_AGES.getOrDefault(cropType.toLowerCase(Locale.ROOT), 7);
    }

    String emitCode(String cropType, int age, long estimateTicks) {
        return "farm:harvest_timing:crop=" + (cropType == null || cropType.isBlank() ? "crop" : cropType.toLowerCase(Locale.ROOT))
            + ":age=" + Math.max(0, age)
            + "/" + getMaxAge(cropType)
            + ":est_ticks=" + Math.max(0L, estimateTicks);
    }
}
