package dev.aicompanion.mod.gather;

public final class GatherDropChanceCalculator {
    public String plan(String query, long currentTick, String dimension, int freeCapacity, int totalCollected, int storedCount, boolean pressured, boolean raining, boolean thundering, boolean danger, int toolStock, int variety) {
        int chance = GatherAdvancedSupport.matches(query, "leaf", "sapling", "flower") ? 35 : GatherAdvancedSupport.matches(query, "honey", "berry") ? 80 : 100;
        return "gather:advanced:drop_chance:chance=" + chance + ":query=" + GatherAdvancedSupport.normalize(query).replace(' ', '_');
    }
}
