package dev.aicompanion.mod.gather;

public final class GatherAlternativeResourceFinder {
    public String plan(String query, long currentTick, String dimension, int freeCapacity, int totalCollected, int storedCount, boolean pressured, boolean raining, boolean thundering, boolean danger, int toolStock, int variety) {
        String alternative = GatherAdvancedSupport.matches(query, "log", "tree") ? "bamboo" : GatherAdvancedSupport.matches(query, "flower") ? "mushroom" : GatherAdvancedSupport.matches(query, "berry") ? "honey" : "none";
        return "gather:advanced:alternative:resource=" + alternative + ":query=" + GatherAdvancedSupport.normalize(query).replace(' ', '_');
    }
}
