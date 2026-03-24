package dev.aicompanion.mod.gather;

public final class GatherKelpHarvester {
    public String plan(String query, long currentTick, String dimension, int freeCapacity, int totalCollected, int storedCount, boolean pressured, boolean raining, boolean thundering, boolean danger, int toolStock, int variety) {
        boolean active = GatherAdvancedSupport.matches(query, "kelp");
        return "gather:advanced:kelp_harvester:active=" + active + ":free=" + freeCapacity + ":weather=" + (raining ? "rain" : "clear");
    }
}
