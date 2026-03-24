package dev.aicompanion.mod.gather;

public final class GatherFlowerPicker {
    public String plan(String query, long currentTick, String dimension, int freeCapacity, int totalCollected, int storedCount, boolean pressured, boolean raining, boolean thundering, boolean danger, int toolStock, int variety) {
        boolean active = GatherAdvancedSupport.matches(query, "flower", "dandelion", "rose", "tulip");
        return "gather:advanced:flower_picker:active=" + active + ":weather=" + (raining ? "wet" : "clear") + ":free=" + freeCapacity;
    }
}
