package dev.aicompanion.mod.gather;

public final class GatherCactusHarvester {
    public String plan(String query, long currentTick, String dimension, int freeCapacity, int totalCollected, int storedCount, boolean pressured, boolean raining, boolean thundering, boolean danger, int toolStock, int variety) {
        boolean active = GatherAdvancedSupport.matches(query, "cactus");
        return "gather:advanced:cactus_harvester:active=" + active + ":inventory=" + pressured + ":season=" + GatherAdvancedSupport.season(currentTick);
    }
}
