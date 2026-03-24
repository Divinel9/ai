package dev.aicompanion.mod.gather;

public final class GatherTimeBudgetManager {
    public String plan(String query, long currentTick, String dimension, int freeCapacity, int totalCollected, int storedCount, boolean pressured, boolean raining, boolean thundering, boolean danger, int toolStock, int variety) {
        int phase = (int) (Math.max(0L, currentTick) % 24000L);
        String budget = phase > 12000 || danger ? "short" : pressured ? "medium" : "long";
        return "gather:advanced:time_budget:budget=" + budget + ":day_tick=" + phase + ":rain=" + raining;
    }
}
