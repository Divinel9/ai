package dev.aicompanion.mod.gather;

final class FarmingHarvestEstimator {
    record HarvestEstimate(int yield, long remainingTicks, int ripePercent) {}

    private final FarmingYieldPredictor farmingYieldPredictor = new FarmingYieldPredictor();
    private final FarmingGrowthPredictor farmingGrowthPredictor = new FarmingGrowthPredictor();

    HarvestEstimate estimate(String cropType, int fieldArea, double soilQuality, int age, int maxAge, int lightLevel, boolean hydrated) {
        int yield = this.farmingYieldPredictor.predictYield(cropType, fieldArea, soilQuality);
        long remaining = this.farmingGrowthPredictor.predictRemainingTicks(cropType, age, maxAge, lightLevel, hydrated, soilQuality);
        int ripePercent = maxAge <= 0 ? 0 : (int) Math.round(Math.max(0.0D, Math.min(1.0D, age / (double) Math.max(1, maxAge))) * 100.0D);
        return new HarvestEstimate(yield, remaining, ripePercent);
    }

    String emitCode(String cropType, HarvestEstimate estimate) {
        HarvestEstimate resolved = estimate == null ? new HarvestEstimate(0, 0L, 0) : estimate;
        return "farm:harvest_estimate:crop=" + (cropType == null || cropType.isBlank() ? "crop" : cropType)
            + ":yield=" + resolved.yield()
            + ":remaining=" + resolved.remainingTicks()
            + ":ripe=" + resolved.ripePercent();
    }
}
