package dev.aicompanion.mod.gather;

public final class MiningPrismarineCollector {
    public String plan(String query, int targetY, int corridorLength, int oreMatches, int exposedMatches, boolean caveOpen, boolean lavaRisk, boolean waterRisk, boolean gravelRisk, boolean inNether, int stock) {
        boolean active = MiningAdvancedSupport.matches(query, "prismarine");
        return "gather:mining:prismarine_collector:active=" + active + ":water=" + waterRisk + ":utility=" + stock;
    }
}
