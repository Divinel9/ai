package dev.aicompanion.mod.gather;

final class FarmingHarvestOptimizer {
    private final FarmingAdvancedPlannerCore plannerCore = new FarmingAdvancedPlannerCore();

    String emitCode(String cropType, int ripe, int fieldArea, double soilQuality, String weatherType) {
        int score = this.plannerCore.automationScore(cropType, fieldArea, soilQuality, weatherType, 12);
        return "farm:harvest_optimize:crop=" + GatherStringSupport.normalize(cropType, "crop")
            + ":ripe=" + Math.max(0, ripe)
            + ":score=" + score
            + ":priority=" + (ripe > Math.max(0, fieldArea) / 3 ? "high" : "normal");
    }
}
