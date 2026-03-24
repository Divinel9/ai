package dev.aicompanion.mod.gather;

public final class MiningCopperSpecialist {
    public String plan(String query, int targetY, int corridorLength, int oreMatches, int exposedMatches, boolean caveOpen, boolean lavaRisk, boolean waterRisk, boolean gravelRisk, boolean inNether, int stock) {
        boolean active = MiningAdvancedSupport.matches(query, "copper");
        return "gather:mining:copper_specialist:active=" + active + ":grade=" + MiningAdvancedSupport.grade(oreMatches, exposedMatches) + ":stock=" + stock;
    }
}
