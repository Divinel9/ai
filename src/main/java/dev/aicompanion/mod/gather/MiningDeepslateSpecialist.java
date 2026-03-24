package dev.aicompanion.mod.gather;

public final class MiningDeepslateSpecialist {
    public String plan(String query, int targetY, int corridorLength, int oreMatches, int exposedMatches, boolean caveOpen, boolean lavaRisk, boolean waterRisk, boolean gravelRisk, boolean inNether, int stock) {
        boolean active = targetY <= 8 || MiningAdvancedSupport.matches(query, "deepslate");
        return "gather:mining:deepslate_specialist:active=" + active + ":target_y=" + targetY + ":grade=" + MiningAdvancedSupport.grade(oreMatches, exposedMatches);
    }
}
