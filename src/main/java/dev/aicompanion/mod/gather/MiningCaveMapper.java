package dev.aicompanion.mod.gather;

public final class MiningCaveMapper {
    public String plan(String query, int targetY, int corridorLength, int oreMatches, int exposedMatches, boolean caveOpen, boolean lavaRisk, boolean waterRisk, boolean gravelRisk, boolean inNether, int stock) {
        int nodes = MiningAdvancedSupport.clamp(Math.max(1, exposedMatches + (caveOpen ? 2 : 0)), 1, 12);
        return "gather:mining:cave_mapper:nodes=" + nodes + ":open=" + caveOpen + ":risk=" + (lavaRisk || waterRisk);
    }
}
