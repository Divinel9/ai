package dev.aicompanion.mod.gather;

public final class GatherEfficiencyAnalyzer {
    public String plan(String query, long currentTick, String dimension, int freeCapacity, int totalCollected, int storedCount, boolean pressured, boolean raining, boolean thundering, boolean danger, int toolStock, int variety) {
        String grade = totalCollected > storedCount ? "high" : pressured || danger ? "medium" : "low";
        return "gather:advanced:efficiency:grade=" + grade + ":collected=" + totalCollected + ":free=" + freeCapacity;
    }
}
