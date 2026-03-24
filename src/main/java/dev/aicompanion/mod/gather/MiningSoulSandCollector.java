package dev.aicompanion.mod.gather;

public final class MiningSoulSandCollector {
    public String plan(String query, int targetY, int corridorLength, int oreMatches, int exposedMatches, boolean caveOpen, boolean lavaRisk, boolean waterRisk, boolean gravelRisk, boolean inNether, int stock) {
        boolean active = inNether && MiningAdvancedSupport.matches(query, "soul_sand", "soul_soil");
        return "gather:mining:soul_sand_collector:active=" + active + ":grade=" + MiningAdvancedSupport.grade(oreMatches, exposedMatches) + ":nether=" + inNether;
    }
}
