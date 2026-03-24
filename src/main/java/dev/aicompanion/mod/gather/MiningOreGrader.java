package dev.aicompanion.mod.gather;

public final class MiningOreGrader {
    public String plan(String query, int targetY, int corridorLength, int oreMatches, int exposedMatches, boolean caveOpen, boolean lavaRisk, boolean waterRisk, boolean gravelRisk, boolean inNether, int stock) {
        return "gather:mining:ore_grader:resource=" + MiningAdvancedSupport.normalize(query).replace(' ', '_') + ":grade=" + MiningAdvancedSupport.grade(oreMatches, exposedMatches) + ":exposed=" + exposedMatches;
    }
}
