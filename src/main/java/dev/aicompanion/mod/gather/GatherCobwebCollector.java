package dev.aicompanion.mod.gather;

public final class GatherCobwebCollector {
    public String plan(String query, long currentTick, String dimension, int freeCapacity, int totalCollected, int storedCount, boolean pressured, boolean raining, boolean thundering, boolean danger, int toolStock, int variety) {
        boolean active = GatherAdvancedSupport.matches(query, "cobweb", "web");
        return "gather:advanced:cobweb_collector:active=" + active + ":danger=" + danger + ":tool_stock=" + toolStock;
    }
}
