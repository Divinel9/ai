package dev.aicompanion.mod.gather;

public final class GatherExperienceTracker {
    public String plan(String query, long currentTick, String dimension, int freeCapacity, int totalCollected, int storedCount, boolean pressured, boolean raining, boolean thundering, boolean danger, int toolStock, int variety) {
        int score = GatherAdvancedSupport.clamp(totalCollected + storedCount + variety, 0, 999);
        return "gather:advanced:experience:score=" + score + ":variety=" + variety + ":stored=" + storedCount;
    }
}
