package dev.aicompanion.mod.gather;

public final class MiningDripstoneCollector {
    public String plan(String query, int targetY, int corridorLength, int oreMatches, int exposedMatches, boolean caveOpen, boolean lavaRisk, boolean waterRisk, boolean gravelRisk, boolean inNether, int stock) {
        boolean active = MiningAdvancedSupport.matches(query, "dripstone") || caveOpen;
        return "gather:mining:dripstone_collector:active=" + active + ":cave=" + caveOpen + ":grade=" + MiningAdvancedSupport.grade(oreMatches, exposedMatches);
    }
}
