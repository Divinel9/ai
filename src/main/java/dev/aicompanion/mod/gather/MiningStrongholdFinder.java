package dev.aicompanion.mod.gather;

public final class MiningStrongholdFinder {
    public String plan(String query, int targetY, int corridorLength, int oreMatches, int exposedMatches, boolean caveOpen, boolean lavaRisk, boolean waterRisk, boolean gravelRisk, boolean inNether, int stock) {
        boolean active = MiningAdvancedSupport.matches(query, "stronghold", "portal", "end");
        return "gather:mining:stronghold_finder:active=" + active + ":depth=" + targetY + ":support=" + stock;
    }
}
