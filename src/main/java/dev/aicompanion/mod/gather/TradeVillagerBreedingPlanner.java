package dev.aicompanion.mod.gather;

final class TradeVillagerBreedingPlanner {
    static final int VILLAGER_BREEDING_BEDS_NEEDED = 1;

    record VillagerBreedingPlan(int currentVillagers, int targetProfessions, int villagersNeeded, int bedsNeeded) {}

    VillagerBreedingPlan planVillagerBreeding(int currentVillagers, int targetProfessions) {
        int normalizedCurrent = Math.max(0, currentVillagers);
        int normalizedTarget = Math.max(0, targetProfessions);
        int villagersNeeded = Math.max(0, normalizedTarget - normalizedCurrent);
        return new VillagerBreedingPlan(
            normalizedCurrent,
            normalizedTarget,
            villagersNeeded,
            villagersNeeded * VILLAGER_BREEDING_BEDS_NEEDED
        );
    }

    String emitCode(VillagerBreedingPlan plan) {
        VillagerBreedingPlan safePlan = plan == null ? new VillagerBreedingPlan(0, 0, 0, 0) : plan;
        return "trade:villager_breeding:current=" + safePlan.currentVillagers()
            + ":target=" + safePlan.targetProfessions()
            + ":needed=" + safePlan.villagersNeeded()
            + ":beds=" + safePlan.bedsNeeded();
    }
}
