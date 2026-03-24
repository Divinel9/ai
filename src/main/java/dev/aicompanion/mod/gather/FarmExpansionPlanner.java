package dev.aicompanion.mod.gather;

final class FarmExpansionPlanner {
    static final int YIELD_PER_BLOCK = 2;
    static final int WATER_BLOCK_INTERVAL = 8;
    static final int COST_PER_BLOCK = 1;
    static final int COST_PER_WATER = 3;

    record ExpansionPlan(int additionalBlocks, int additionalWater, int estimatedCost) {}

    ExpansionPlan planExpansion(int currentProduction, int targetProduction) {
        int deficit = Math.max(0, targetProduction - currentProduction);
        int additionalBlocks = calculateBlocksNeeded(deficit);
        int additionalWater = additionalBlocks <= 0 ? 0 : Math.max(1, (int) Math.ceil(additionalBlocks / (double) WATER_BLOCK_INTERVAL));
        int estimatedCost = additionalBlocks * COST_PER_BLOCK + additionalWater * COST_PER_WATER;
        return new ExpansionPlan(additionalBlocks, additionalWater, estimatedCost);
    }

    int calculateBlocksNeeded(int deficit) {
        if (deficit <= 0) {
            return 0;
        }
        return (int) Math.ceil(deficit / (double) YIELD_PER_BLOCK);
    }

    String emitPlanCode(ExpansionPlan plan) {
        if (plan == null) {
            return "farming:expansion:blocks=0:water=0:cost=0";
        }
        return "farming:expansion:blocks="
            + Math.max(0, plan.additionalBlocks())
            + ":water="
            + Math.max(0, plan.additionalWater())
            + ":cost="
            + Math.max(0, plan.estimatedCost());
    }
}
