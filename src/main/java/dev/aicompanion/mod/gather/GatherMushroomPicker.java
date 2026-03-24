package dev.aicompanion.mod.gather;

public final class GatherMushroomPicker {
    public String plan(String query, long currentTick, String dimension, int freeCapacity, int totalCollected, int storedCount, boolean pressured, boolean raining, boolean thundering, boolean danger, int toolStock, int variety) {
        boolean active = GatherAdvancedSupport.matches(query, "mushroom");
        return "gather:advanced:mushroom_picker:active=" + active + ":storm=" + thundering + ":dimension=" + GatherAdvancedSupport.normalize(dimension).replace(':', '_');
    }
}
