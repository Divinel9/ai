package dev.aicompanion.mod.gather;

public final class MiningEndStoneCollector {
    public String plan(String query, int targetY, int corridorLength, int oreMatches, int exposedMatches, boolean caveOpen, boolean lavaRisk, boolean waterRisk, boolean gravelRisk, boolean inNether, int stock) {
        boolean active = MiningAdvancedSupport.matches(query, "end_stone", "endstone");
        return "gather:mining:end_stone_collector:active=" + active + ":bulk=" + MiningAdvancedSupport.clamp(corridorLength / 4 + 1, 1, 12) + ":stock=" + stock;
    }
}
