package dev.aicompanion.mod.gather;

final class FarmingAreaOptimizer {
    static final double MIN_YIELD_PER_BLOCK = 0.25D;
    static final double DEMAND_BUFFER_MULTIPLIER = 2.0D;
    static final int WATER_COVERAGE_BLOCKS = 81;
    static final double EFFICIENCY_EXCELLENT = 1.5D;
    static final double EFFICIENCY_GOOD = 1.0D;
    static final double EFFICIENCY_FAIR = 0.6D;

    int calculateOptimalArea(int dailyDemand, double yieldPerBlock) {
        double safeYield = Math.max(MIN_YIELD_PER_BLOCK, yieldPerBlock);
        return Math.max(1, (int) Math.ceil((Math.max(0, dailyDemand) * DEMAND_BUFFER_MULTIPLIER) / safeYield));
    }

    String getEfficiencyRating(int area, int yield) {
        int normalizedArea = Math.max(1, area);
        double ratio = Math.max(0, yield) / (double) normalizedArea;
        if (ratio >= EFFICIENCY_EXCELLENT) {
            return "excellent";
        }
        if (ratio >= EFFICIENCY_GOOD) {
            return "good";
        }
        if (ratio >= EFFICIENCY_FAIR) {
            return "fair";
        }
        return "poor";
    }

    boolean shouldExpand(int currentArea, int demand, double currentYield) {
        int targetArea = calculateOptimalArea(demand, currentYield);
        return Math.max(0, currentArea) < targetArea;
    }

    int getWaterCoverage(int area, int waterSources) {
        int normalizedArea = Math.max(1, area);
        int coverage = Math.max(0, waterSources) * WATER_COVERAGE_BLOCKS;
        return Math.max(0, Math.min(100, (int) Math.round((coverage * 100.0D) / normalizedArea)));
    }

    int getWaterCoverage(int width, int depth, int waterSources, boolean useDimensions) {
        int normalizedWidth = Math.max(1, width);
        int normalizedDepth = Math.max(1, depth);
        return getWaterCoverage(normalizedWidth * normalizedDepth, waterSources);
    }

    String emitCode(int dailyDemand, int optimalArea) {
        return "farm:area:daily_demand=" + Math.max(0, dailyDemand) + ":optimal=" + Math.max(1, optimalArea);
    }
}
