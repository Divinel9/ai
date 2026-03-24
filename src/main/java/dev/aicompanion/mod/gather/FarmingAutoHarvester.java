package dev.aicompanion.mod.gather;

final class FarmingAutoHarvester {
    private final FarmingAdvancedPlannerCore plannerCore = new FarmingAdvancedPlannerCore();

    String emitCode(String cropType, int ripe, int fieldArea, double soilQuality, String weatherType, int lightLevel) {
        int score = this.plannerCore.automationScore(cropType, fieldArea, soilQuality, weatherType, lightLevel);
        return "farm:auto_harvester:crop=" + GatherStringSupport.normalize(cropType, "crop")
            + ":ripe=" + Math.max(0, ripe)
            + ":score=" + score
            + ":action=" + (ripe > 0 ? "harvest" : "wait");
    }
}
