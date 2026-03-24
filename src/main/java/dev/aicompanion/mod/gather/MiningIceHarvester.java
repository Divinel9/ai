package dev.aicompanion.mod.gather;

public final class MiningIceHarvester {
    public String plan(String query, int targetY, int corridorLength, int oreMatches, int exposedMatches, boolean caveOpen, boolean lavaRisk, boolean waterRisk, boolean gravelRisk, boolean inNether, int stock) {
        boolean active = MiningAdvancedSupport.matches(query, "ice", "packed_ice", "blue_ice");
        return "gather:mining:ice_harvester:active=" + active + ":stock=" + stock + ":water=" + waterRisk;
    }
}
