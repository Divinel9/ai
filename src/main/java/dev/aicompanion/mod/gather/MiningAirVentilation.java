package dev.aicompanion.mod.gather;

public final class MiningAirVentilation {
    public String plan(String query, int targetY, int corridorLength, int oreMatches, int exposedMatches, boolean caveOpen, boolean lavaRisk, boolean waterRisk, boolean gravelRisk, boolean inNether, int stock) {
        int vents = MiningAdvancedSupport.clamp(Math.max(1, corridorLength / 10 + (caveOpen ? 1 : 0)), 1, 6);
        return "gather:mining:air_ventilation:vents=" + vents + ":nether=" + inNether + ":openings=" + exposedMatches;
    }
}
