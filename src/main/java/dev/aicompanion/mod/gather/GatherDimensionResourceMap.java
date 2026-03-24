package dev.aicompanion.mod.gather;

public final class GatherDimensionResourceMap {
    public String plan(String query, long currentTick, String dimension, int freeCapacity, int totalCollected, int storedCount, boolean pressured, boolean raining, boolean thundering, boolean danger, int toolStock, int variety) {
        return "gather:advanced:dimension_map:dimension=" + GatherAdvancedSupport.normalize(dimension).replace(':', '_') + ":query=" + GatherAdvancedSupport.normalize(query).replace(' ', '_');
    }
}
