package dev.aicompanion.mod.gather;

public final class GatherDangerAwareness {
    public String plan(String query, long currentTick, String dimension, int freeCapacity, int totalCollected, int storedCount, boolean pressured, boolean raining, boolean thundering, boolean danger, int toolStock, int variety) {
        String level = danger || thundering ? "high" : pressured ? "medium" : "low";
        return "gather:advanced:danger:level=" + level + ":storm=" + thundering + ":inventory=" + pressured;
    }
}
