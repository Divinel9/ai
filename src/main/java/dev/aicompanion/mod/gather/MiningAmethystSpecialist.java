package dev.aicompanion.mod.gather;

public final class MiningAmethystSpecialist {
    public String plan(String query, int targetY, int corridorLength, int oreMatches, int exposedMatches, boolean caveOpen, boolean lavaRisk, boolean waterRisk, boolean gravelRisk, boolean inNether, int stock) {
        boolean active = MiningAdvancedSupport.matches(query, "amethyst", "geode");
        return "gather:mining:amethyst_specialist:active=" + active + ":grade=" + MiningAdvancedSupport.grade(oreMatches, exposedMatches) + ":cave=" + caveOpen;
    }
}
