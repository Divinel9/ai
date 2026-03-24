package dev.aicompanion.mod.gather;

public final class MiningBlackstoneCollector {
    public String plan(String query, int targetY, int corridorLength, int oreMatches, int exposedMatches, boolean caveOpen, boolean lavaRisk, boolean waterRisk, boolean gravelRisk, boolean inNether, int stock) {
        boolean active = inNether && MiningAdvancedSupport.matches(query, "blackstone");
        return "gather:mining:blackstone_collector:active=" + active + ":grade=" + MiningAdvancedSupport.grade(oreMatches, exposedMatches) + ":stock=" + stock;
    }
}
