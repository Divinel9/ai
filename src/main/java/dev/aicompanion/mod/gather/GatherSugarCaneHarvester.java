package dev.aicompanion.mod.gather;

public final class GatherSugarCaneHarvester {
    public String plan(String query, long currentTick, String dimension, int freeCapacity, int totalCollected, int storedCount, boolean pressured, boolean raining, boolean thundering, boolean danger, int toolStock, int variety) {
        boolean active = GatherAdvancedSupport.matches(query, "sugar_cane", "sugarcane", "reed");
        return "gather:advanced:sugar_cane_harvester:active=" + active + ":water_bias=" + raining + ":stored=" + storedCount;
    }
}
