package dev.aicompanion.mod.gather;

final class FarmingAutoPlanter {
    private final FarmingAdvancedPlannerCore plannerCore = new FarmingAdvancedPlannerCore();

    String emitCode(String cropType, int seeds, int fieldArea, double soilQuality, int lightLevel) {
        int score = this.plannerCore.automationScore(cropType, fieldArea, soilQuality, "clear", lightLevel);
        return "farm:auto_planter:crop=" + GatherStringSupport.normalize(cropType, "crop")
            + ":seeds=" + Math.max(0, seeds)
            + ":score=" + score
            + ":action=" + (seeds > 0 ? "plant" : "restock");
    }
}
