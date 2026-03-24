package dev.aicompanion.mod.gather;

public final class GatherBiomeResourceMap {
    public String plan(String query, long currentTick, String dimension, int freeCapacity, int totalCollected, int storedCount, boolean pressured, boolean raining, boolean thundering, boolean danger, int toolStock, int variety) {
        String biomeHint = GatherAdvancedSupport.matches(query, "kelp", "seagrass", "coral") ? "ocean" : GatherAdvancedSupport.matches(query, "snow", "ice") ? "frozen" : GatherAdvancedSupport.matches(query, "cactus") ? "desert" : "mixed";
        return "gather:advanced:biome_map:biome=" + biomeHint + ":query=" + GatherAdvancedSupport.normalize(query).replace(' ', '_');
    }
}
