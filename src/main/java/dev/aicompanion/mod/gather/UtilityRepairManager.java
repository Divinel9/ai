package dev.aicompanion.mod.gather;

final class UtilityRepairManager {
    private final UtilityRepairAdvisor utilityRepairAdvisor = new UtilityRepairAdvisor();

    String emitCode(String itemType, int durability, int repairCost, int replaceCost) {
        return this.utilityRepairAdvisor.analyzeRepairVsReplace(itemType, durability, repairCost, replaceCost);
    }
}
