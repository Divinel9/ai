package dev.aicompanion.mod.gather;

public final class GatherCoralCollector {
    public String plan(String query, long currentTick, String dimension, int freeCapacity, int totalCollected, int storedCount, boolean pressured, boolean raining, boolean thundering, boolean danger, int toolStock, int variety) {
        boolean active = GatherAdvancedSupport.matches(query, "coral");
        return "gather:advanced:coral_collector:active=" + active + ":pressure=" + pressured + ":dimension=" + GatherAdvancedSupport.normalize(dimension).replace(':', '_');
    }
}
