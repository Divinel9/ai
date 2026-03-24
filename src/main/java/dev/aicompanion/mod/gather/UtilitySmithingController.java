package dev.aicompanion.mod.gather;

final class UtilitySmithingController {
    private final UtilitySmithingPlanner utilitySmithingPlanner = new UtilitySmithingPlanner();

    String emitCode(String toolType, String currentMaterial, String targetMaterial, boolean hasTemplate) {
        return this.utilitySmithingPlanner.emitCode(toolType, this.utilitySmithingPlanner.canUpgrade(currentMaterial, targetMaterial, hasTemplate), this.utilitySmithingPlanner.getTemplateCost(targetMaterial));
    }
}
