package dev.aicompanion.mod.gather;

public final class GatherResourceScarcityDetector {
    public String plan(String query, long currentTick, String dimension, int freeCapacity, int totalCollected, int storedCount, boolean pressured, boolean raining, boolean thundering, boolean danger, int toolStock, int variety) {
        String scarcity = totalCollected <= variety ? "high" : totalCollected <= variety * 3 ? "medium" : "low";
        return "gather:advanced:scarcity:level=" + scarcity + ":query=" + GatherAdvancedSupport.normalize(query).replace(' ', '_');
    }
}
