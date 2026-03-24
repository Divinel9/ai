package dev.aicompanion.mod.gather;

public final class MiningSandSpecialist {
    public String plan(String query, int targetY, int corridorLength, int oreMatches, int exposedMatches, boolean caveOpen, boolean lavaRisk, boolean waterRisk, boolean gravelRisk, boolean inNether, int stock) {
        boolean active = MiningAdvancedSupport.matches(query, "sand", "red_sand");
        return "gather:mining:sand_specialist:active=" + active + ":bulk=" + MiningAdvancedSupport.clamp(corridorLength / 3 + 1, 1, 12) + ":gravity=" + gravelRisk;
    }
}
