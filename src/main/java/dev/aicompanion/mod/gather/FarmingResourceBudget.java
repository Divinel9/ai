package dev.aicompanion.mod.gather;

final class FarmingResourceBudget {
    static final int TOOL_DURABILITY_RESERVE = 50;
    static final int SEED_BUDGET_PER_FIELD = 81;
    static final int TORCH_BUDGET_PER_FIELD = 12;
    static final int SEEDS_PER_BLOCK = 1;
    private static final int BONEMEAL_SUPPORT_PER_UNIT = 2;
    private static final int WATER_BUCKET_SUPPORT_PER_UNIT = 9;

    record ResourceBudget(int seedsNeeded, int boneMealNeeded, int torchesNeeded, int fencesNeeded, int deficit) {}

    int calculateBudget(int seedCount, int boneMealCount, int waterBuckets) {
        int seedCapacity = Math.max(0, seedCount) / SEEDS_PER_BLOCK;
        int fertilizerCapacity = Math.max(0, boneMealCount) * BONEMEAL_SUPPORT_PER_UNIT;
        int irrigationCapacity = Math.max(0, waterBuckets) * WATER_BUCKET_SUPPORT_PER_UNIT;
        if (irrigationCapacity == 0) {
            return Math.min(seedCapacity, fertilizerCapacity == 0 ? seedCapacity : fertilizerCapacity);
        }
        if (fertilizerCapacity == 0) {
            return Math.min(seedCapacity, irrigationCapacity);
        }
        return Math.min(seedCapacity, Math.min(fertilizerCapacity, irrigationCapacity));
    }

    String emitCode(int blocks) {
        return "farm:budget:blocks=" + Math.max(0, blocks);
    }

    ResourceBudget calculateFieldBudget(int fieldCount, int currentSeeds, int currentBoneMeal, int currentTorches, int currentFences) {
        int normalizedFields = Math.max(0, fieldCount);
        int seedsNeeded = Math.max(0, normalizedFields * SEED_BUDGET_PER_FIELD - Math.max(0, currentSeeds));
        int boneMealNeeded = Math.max(0, normalizedFields * 8 - Math.max(0, currentBoneMeal));
        int torchesNeeded = Math.max(0, normalizedFields * TORCH_BUDGET_PER_FIELD - Math.max(0, currentTorches));
        int fencesNeeded = Math.max(0, normalizedFields * 36 - Math.max(0, currentFences));
        int deficit = seedsNeeded + boneMealNeeded + torchesNeeded + fencesNeeded;
        return new ResourceBudget(seedsNeeded, boneMealNeeded, torchesNeeded, fencesNeeded, deficit);
    }
}
