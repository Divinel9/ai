package dev.aicompanion.mod.gather;

public final class GatherSeasonalResource {
    public String plan(String query, long currentTick, String dimension, int freeCapacity, int totalCollected, int storedCount, boolean pressured, boolean raining, boolean thundering, boolean danger, int toolStock, int variety) {
        return "gather:advanced:seasonal:season=" + GatherAdvancedSupport.season(currentTick) + ":query=" + GatherAdvancedSupport.normalize(query).replace(' ', '_') + ":rain=" + raining;
    }
}
