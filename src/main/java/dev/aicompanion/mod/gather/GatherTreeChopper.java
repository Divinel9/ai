package dev.aicompanion.mod.gather;

public final class GatherTreeChopper {
    public String plan(String query, long currentTick, String dimension, int freeCapacity, int totalCollected, int storedCount, boolean pressured, boolean raining, boolean thundering, boolean danger, int toolStock, int variety) {
        boolean active = GatherAdvancedSupport.matches(query, "tree", "log", "wood");
        return "gather:advanced:tree_chopper:active=" + active + ":tool_stock=" + toolStock + ":pressure=" + pressured;
    }
}
