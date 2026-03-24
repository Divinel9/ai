package dev.aicompanion.mod.gather;

public final class GatherToolRequirement {
    public String plan(String query, long currentTick, String dimension, int freeCapacity, int totalCollected, int storedCount, boolean pressured, boolean raining, boolean thundering, boolean danger, int toolStock, int variety) {
        boolean missing = toolStock <= 0;
        return "gather:advanced:tool_requirement:missing=" + missing + ":tool_stock=" + toolStock + ":query=" + GatherAdvancedSupport.normalize(query).replace(' ', '_');
    }
}
