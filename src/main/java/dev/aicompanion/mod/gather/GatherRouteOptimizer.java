package dev.aicompanion.mod.gather;

public final class GatherRouteOptimizer {
    public String plan(String query, long currentTick, String dimension, int freeCapacity, int totalCollected, int storedCount, boolean pressured, boolean raining, boolean thundering, boolean danger, int toolStock, int variety) {
        String mode = danger ? "safe_loop" : pressured ? "return_bias" : "outbound";
        return "gather:advanced:route:mode=" + mode + ":capacity=" + freeCapacity + ":variety=" + variety;
    }
}
