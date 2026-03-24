package dev.aicompanion.mod.gather;

public final class MiningScaffoldingPlacer {
    public String plan(String query, int targetY, int corridorLength, int oreMatches, int exposedMatches, boolean caveOpen, boolean lavaRisk, boolean waterRisk, boolean gravelRisk, boolean inNether, int stock) {
        boolean required = caveOpen || Math.abs(targetY - 64) > 18 || gravelRisk;
        int pieces = required ? MiningAdvancedSupport.clamp(Math.max(4, corridorLength / 2), 4, 32) : 0;
        return "gather:mining:scaffolding:required=" + required + ":pieces=" + pieces + ":stock=" + stock;
    }
}
