package dev.aicompanion.mod.gather;

public final class MiningMineshaftExplorer {
    public String plan(String query, int targetY, int corridorLength, int oreMatches, int exposedMatches, boolean caveOpen, boolean lavaRisk, boolean waterRisk, boolean gravelRisk, boolean inNether, int stock) {
        boolean active = MiningAdvancedSupport.matches(query, "mineshaft") || caveOpen;
        return "gather:mining:mineshaft_explorer:active=" + active + ":corridors=" + MiningAdvancedSupport.clamp(corridorLength / 5 + 1, 1, 8) + ":support=" + stock;
    }
}
