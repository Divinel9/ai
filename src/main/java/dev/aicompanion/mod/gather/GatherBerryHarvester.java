package dev.aicompanion.mod.gather;

public final class GatherBerryHarvester {
    public String plan(String query, long currentTick, String dimension, int freeCapacity, int totalCollected, int storedCount, boolean pressured, boolean raining, boolean thundering, boolean danger, int toolStock, int variety) {
        boolean active = GatherAdvancedSupport.matches(query, "berry", "sweet_berries", "glow_berries");
        return "gather:advanced:berry_harvester:active=" + active + ":season=" + GatherAdvancedSupport.season(currentTick) + ":danger=" + danger;
    }
}
