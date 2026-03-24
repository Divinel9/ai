package dev.aicompanion.mod.gather;

public final class GatherBambooHarvester {
    public String plan(String query, long currentTick, String dimension, int freeCapacity, int totalCollected, int storedCount, boolean pressured, boolean raining, boolean thundering, boolean danger, int toolStock, int variety) {
        boolean active = GatherAdvancedSupport.matches(query, "bamboo");
        return "gather:advanced:bamboo_harvester:active=" + active + ":growth=" + (raining ? "fast" : "normal") + ":stored=" + storedCount;
    }
}
