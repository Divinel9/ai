package dev.aicompanion.mod.gather;

final class FarmingAutoFertilizer {
    private final FarmingAdvancedPlannerCore plannerCore = new FarmingAdvancedPlannerCore();

    String emitCode(String cropType, int boneMeal, int fieldArea, double soilQuality) {
        int score = this.plannerCore.automationScore(cropType, fieldArea, soilQuality, "clear", 12);
        return "farm:auto_fertilizer:crop=" + GatherStringSupport.normalize(cropType, "crop")
            + ":bone_meal=" + Math.max(0, boneMeal)
            + ":score=" + score
            + ":action=" + (boneMeal > 0 ? "boost" : "collect");
    }
}
