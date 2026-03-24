package dev.aicompanion.mod.gather;

public final class GatherLeafCollector {
    public String plan(String query, long currentTick, String dimension, int freeCapacity, int totalCollected, int storedCount, boolean pressured, boolean raining, boolean thundering, boolean danger, int toolStock, int variety) {
        boolean active = GatherAdvancedSupport.matches(query, "leaf", "leaves");
        return "gather:advanced:leaf_collector:active=" + active + ":drop_chance=" + 35 + ":tool_stock=" + toolStock;
    }
}
