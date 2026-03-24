package dev.aicompanion.mod.gather;

public final class MiningShaftSinker {
    public String plan(String query, int targetY, int corridorLength, int oreMatches, int exposedMatches, boolean caveOpen, boolean lavaRisk, boolean waterRisk, boolean gravelRisk, boolean inNether, int stock) {
        int depth = Math.max(0, 64 - targetY);
        return "gather:mining:shaft_sinker:depth=" + depth + ":guarded=" + (lavaRisk || gravelRisk) + ":stock=" + Math.max(0, stock);
    }
}
