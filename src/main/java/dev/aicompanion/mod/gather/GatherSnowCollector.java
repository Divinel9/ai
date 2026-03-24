package dev.aicompanion.mod.gather;

public final class GatherSnowCollector {
    public String plan(String query, long currentTick, String dimension, int freeCapacity, int totalCollected, int storedCount, boolean pressured, boolean raining, boolean thundering, boolean danger, int toolStock, int variety) {
        boolean active = GatherAdvancedSupport.matches(query, "snow", "snowball");
        return "gather:advanced:snow_collector:active=" + active + ":season=" + GatherAdvancedSupport.season(currentTick) + ":free=" + freeCapacity;
    }
}
