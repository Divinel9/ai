package dev.aicompanion.mod.gather;

public final class MiningCrosscut {
    public String plan(String query, int targetY, int corridorLength, int oreMatches, int exposedMatches, boolean caveOpen, boolean lavaRisk, boolean waterRisk, boolean gravelRisk, boolean inNether, int stock) {
        int branches = MiningAdvancedSupport.clamp(Math.max(1, oreMatches + exposedMatches), 1, 10);
        return "gather:mining:crosscut:branches=" + branches + ":spacing=" + MiningAdvancedSupport.clamp(corridorLength / 4 + 2, 2, 8) + ":risk=" + (lavaRisk || waterRisk);
    }
}
