package dev.aicompanion.mod.gather;

public final class GatherPriorityEngine {
    public String plan(String query, long currentTick, String dimension, int freeCapacity, int totalCollected, int storedCount, boolean pressured, boolean raining, boolean thundering, boolean danger, int toolStock, int variety) {
        String focus = danger ? "survival" : GatherAdvancedSupport.normalize(query).isBlank() ? "scan" : GatherAdvancedSupport.normalize(query).replace(' ', '_');
        return "gather:advanced:priority:focus=" + focus + ":danger=" + danger + ":inventory=" + pressured;
    }
}
