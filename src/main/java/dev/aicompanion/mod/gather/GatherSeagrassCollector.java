package dev.aicompanion.mod.gather;

public final class GatherSeagrassCollector {
    public String plan(String query, long currentTick, String dimension, int freeCapacity, int totalCollected, int storedCount, boolean pressured, boolean raining, boolean thundering, boolean danger, int toolStock, int variety) {
        boolean active = GatherAdvancedSupport.matches(query, "seagrass");
        return "gather:advanced:seagrass_collector:active=" + active + ":dimension=" + GatherAdvancedSupport.normalize(dimension).replace(':', '_') + ":free=" + freeCapacity;
    }
}
