package dev.aicompanion.mod.gather;

public final class GatherHoneyCollector {
    public String plan(String query, long currentTick, String dimension, int freeCapacity, int totalCollected, int storedCount, boolean pressured, boolean raining, boolean thundering, boolean danger, int toolStock, int variety) {
        boolean active = GatherAdvancedSupport.matches(query, "honey", "beehive", "bee");
        return "gather:advanced:honey_collector:active=" + active + ":storm=" + thundering + ":tool_stock=" + toolStock;
    }
}
