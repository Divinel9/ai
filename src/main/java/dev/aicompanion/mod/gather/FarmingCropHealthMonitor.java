package dev.aicompanion.mod.gather;

final class FarmingCropHealthMonitor {
    private final FarmingAdvancedPlannerCore plannerCore = new FarmingAdvancedPlannerCore();

    String emitCode(String cropType, double soilQuality, int hydration, int lightLevel, int pests) {
        return "farm:crop_health:crop=" + GatherStringSupport.normalize(cropType, "crop")
            + ":status=" + this.plannerCore.healthBand(soilQuality, hydration, lightLevel, pests)
            + ":hydration=" + Math.max(0, hydration)
            + ":pests=" + Math.max(0, pests);
    }
}
