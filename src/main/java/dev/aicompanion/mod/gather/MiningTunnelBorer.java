package dev.aicompanion.mod.gather;

public final class MiningTunnelBorer {
    public String plan(String query, int targetY, int corridorLength, int oreMatches, int exposedMatches, boolean caveOpen, boolean lavaRisk, boolean waterRisk, boolean gravelRisk, boolean inNether, int stock) {
        int width = MiningAdvancedSupport.clamp(Math.max(2, oreMatches > 0 ? 3 : 2), 2, 5);
        return "gather:mining:tunnel_borer:width=" + width + ":length=" + Math.max(0, corridorLength) + ":cave=" + caveOpen;
    }
}
