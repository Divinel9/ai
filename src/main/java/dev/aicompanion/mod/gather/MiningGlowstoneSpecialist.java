package dev.aicompanion.mod.gather;

public final class MiningGlowstoneSpecialist {
    public String plan(String query, int targetY, int corridorLength, int oreMatches, int exposedMatches, boolean caveOpen, boolean lavaRisk, boolean waterRisk, boolean gravelRisk, boolean inNether, int stock) {
        boolean active = inNether && MiningAdvancedSupport.matches(query, "glowstone");
        return "gather:mining:glowstone_specialist:active=" + active + ":grade=" + MiningAdvancedSupport.grade(oreMatches, exposedMatches) + ":risk=" + lavaRisk;
    }
}
