package dev.aicompanion.mod.gather;

public final class GatherMultiTargetPlanner {
    public String plan(String query, long currentTick, String dimension, int freeCapacity, int totalCollected, int storedCount, boolean pressured, boolean raining, boolean thundering, boolean danger, int toolStock, int variety) {
        int targets = GatherAdvancedSupport.clamp(Math.max(1, variety / 2 + (GatherAdvancedSupport.normalize(query).isBlank() ? 1 : 0)), 1, 6);
        return "gather:advanced:multi_target:targets=" + targets + ":query=" + GatherAdvancedSupport.normalize(query).replace(' ', '_');
    }
}
