package dev.aicompanion.mod.gather;

public final class MiningBasaltCollector {
    public String plan(String query, int targetY, int corridorLength, int oreMatches, int exposedMatches, boolean caveOpen, boolean lavaRisk, boolean waterRisk, boolean gravelRisk, boolean inNether, int stock) {
        boolean active = inNether && MiningAdvancedSupport.matches(query, "basalt");
        return "gather:mining:basalt_collector:active=" + active + ":bulk=" + MiningAdvancedSupport.clamp(corridorLength / 4 + 1, 1, 10) + ":lava=" + lavaRisk;
    }
}
