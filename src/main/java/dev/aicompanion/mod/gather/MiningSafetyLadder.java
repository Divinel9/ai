package dev.aicompanion.mod.gather;

public final class MiningSafetyLadder {
    public String plan(String query, int targetY, int corridorLength, int oreMatches, int exposedMatches, boolean caveOpen, boolean lavaRisk, boolean waterRisk, boolean gravelRisk, boolean inNether, int stock) {
        boolean required = caveOpen || targetY < 48;
        int rungs = required ? MiningAdvancedSupport.clamp(Math.abs(targetY - 64) / 3, 4, 32) : 0;
        return "gather:mining:safety_ladder:required=" + required + ":rungs=" + rungs + ":stock=" + Math.max(0, stock);
    }
}
