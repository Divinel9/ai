package dev.aicompanion.mod.gather;

public final class GatherWeatherAwareness {
    public String plan(String query, long currentTick, String dimension, int freeCapacity, int totalCollected, int storedCount, boolean pressured, boolean raining, boolean thundering, boolean danger, int toolStock, int variety) {
        String weather = thundering ? "storm" : raining ? "rain" : "clear";
        return "gather:advanced:weather:state=" + weather + ":season=" + GatherAdvancedSupport.season(currentTick) + ":danger=" + danger;
    }
}
