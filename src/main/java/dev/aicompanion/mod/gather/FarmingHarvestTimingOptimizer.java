package dev.aicompanion.mod.gather;

import java.util.Locale;

final class FarmingHarvestTimingOptimizer {
    static final double HARVEST_EFFICIENCY_THRESHOLD = 0.85D;
    static final double HARVEST_THRESHOLD_RATIO = 0.8D;
    static final double PARTIAL_HARVEST_MIN = 0.5D;
    static final double HARVEST_PRIORITY_SCORE = 0.7D;
    private static final long DEFAULT_GROWTH_TICKS = 24000L;

    long calculateOptimalHarvestTime(String cropType, long plantedTick, long currentTick) {
        long growthTicks = estimatedGrowthTicks(cropType);
        long readyTick = Math.max(0L, plantedTick) + growthTicks;
        if (growthTicks < DEFAULT_GROWTH_TICKS) {
            return Math.max(currentTick, readyTick);
        }
        long efficientTick = Math.max(0L, plantedTick) + Math.round(growthTicks * HARVEST_EFFICIENCY_THRESHOLD);
        return currentTick >= efficientTick ? Math.max(currentTick, readyTick) : efficientTick;
    }

    private long estimatedGrowthTicks(String cropType) {
        return switch (normalize(cropType)) {
            case "beetroot" -> 18000L;
            case "carrot", "potato" -> 22000L;
            default -> DEFAULT_GROWTH_TICKS;
        };
    }

    private String normalize(String cropType) {
        return cropType == null || cropType.isBlank() ? "wheat" : cropType.toLowerCase(Locale.ROOT);
    }

    boolean shouldStartHarvest(int matureCount, int totalCount) {
        if (totalCount <= 0) {
            return false;
        }
        return matureCount / (double) totalCount >= HARVEST_THRESHOLD_RATIO;
    }

    String selectHarvestMode(int matureCount, int totalCount) {
        if (totalCount <= 0) {
            return "observe";
        }
        double ratio = matureCount / (double) totalCount;
        if (ratio >= HARVEST_THRESHOLD_RATIO) {
            return "full";
        }
        if (ratio >= PARTIAL_HARVEST_MIN) {
            return "partial";
        }
        return "wait";
    }
}
